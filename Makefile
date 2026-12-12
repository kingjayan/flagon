.DEFAULT_GOAL := help

GRADLE := ./gradlew
WEB := web
BUNDLES := $(WEB)/public/flagon

ARGS ?=
MINECRAFT ?= 1.8.9
APP ?=
BACKENDS ?=
FAST_ANALYSIS ?=
N ?= 3
ENGINES ?= chromium firefox

PROGRAMS := $(sort $(patsubst vendor/%/,%,$(dir $(wildcard vendor/*/*.jar))))
APP_FLAG := $(if $(APP),-Pflagon.app=$(APP))
BUILD_FLAGS := $(if $(BACKENDS),-Pflagon.backends=$(BACKENDS)) $(if $(FAST_ANALYSIS),-Pflagon.fastAnalysis)


.PHONY: help setup deps browsers fast bundles app vendor verify-bundles \
        playground minecraft bundles-release size test wasi browser flake typecheck lint shaders build-site \
        deploy-private dev serve check report merge-reports watch version release publish standalone clean

help: ## show available commands
	@grep -hE '^[a-z-]+:.*## ' $(MAKEFILE_LIST) \
		| awk 'BEGIN { FS = ":.*## " }; { printf "  %-20s %s\n", $$1, $$2 }'

setup: deps browsers ## install project dependencies and browser test engines

deps: ## install web dependencies
	cd $(WEB) && bun install --frozen-lockfile

browsers: ## install Playwright engines and their system dependencies (ENGINES="chromium firefox")
	cd $(WEB) && bunx playwright install-deps $(ENGINES)
	cd $(WEB) && bunx playwright install $(ENGINES)

fast: ## compile the fast development bundles
	$(GRADLE) bundlesFast
	@$(MAKE) verify-bundles
	@echo "Fast bundles built. Run 'make bundles' for the full build."

bundles: ## compile Java to WebAssembly and JavaScript (BACKENDS=wasm,jspi,js for some, FAST_ANALYSIS=1)
	$(GRADLE) $(BUILD_FLAGS) bundles
	@$(MAKE) verify-bundles

debug: ## compile the bundles with WebAssembly source maps for browser devtools
	$(GRADLE) -Pflagon.debug $(BUILD_FLAGS) bundles
	@$(MAKE) verify-bundles

playground: ## compile javac and TeaVM to wasm for the in-browser playground
	$(GRADLE) -p web/playground :compiler:dist
	rm -rf $(BUNDLES)/playground
	mkdir -p $(BUNDLES)
	cp -R web/playground/compiler/build/dist $(BUNDLES)/playground

app: ## build each program in vendor/<name>/ as the bundle <name> (APP=name, BACKENDS=jspi, FAST_ANALYSIS=1)
	@test -n "$(PROGRAMS)" || { \
		echo "no programs in vendor/; put each one's JARs in vendor/<name>/"; \
		exit 1; \
	}
	$(GRADLE) $(APP_FLAG) $(BUILD_FLAGS) bundles
	@$(MAKE) verify-bundles
	@echo "Built $(or $(APP),$(PROGRAMS)) into $(BUNDLES)/"
	@echo "Run 'make dev' and open http://localhost:5273/"

vendor: ## fetch the programs shared as submodules in .gitmodules
	git submodule update --init -- vendor

minecraft: ## download Minecraft versions from Mojang into vendor/<version>/ (MINECRAFT="1.8.9 1.12.2")
	@for version in $(MINECRAFT); do \
		if git config -f .gitmodules --get submodule.vendor/$$version.path > /dev/null; then \
			git submodule update --init vendor/$$version || exit 1; \
		fi; \
		(cd $(WEB) && bun vendor-minecraft.ts $$version) || exit 1; \
	done

verify-bundles: ## verify generated bundles contain compiled output
	@for bundle in $(BUNDLES)/js/*.js $(BUNDLES)/wasm/*.wasm $(BUNDLES)/jspi/*.wasm; do \
		test -f "$$bundle" || continue; \
		size=$$(wc -c < "$$bundle" | tr -d " "); \
		test $$size -ge 20000 || { \
			echo "$$bundle is only $$size bytes; run 'make clean' and rebuild"; \
			exit 1; \
		}; \
		if grep -q "Unresolved compilation problem" "$$bundle"; then \
			echo "$$bundle contains an unresolved compilation error"; \
			exit 1; \
		fi; \
	done
	@for catalog in $(BUNDLES)/*.catalog.json; do \
		test -f "$$catalog" || continue; \
		grep -q '"id"' "$$catalog" || { \
			echo "$$catalog contains no programs"; \
			exit 1; \
		}; \
	done

bundles-release: ## build release bundles and check their size budgets
	$(GRADLE) -Pflagon.release bundles
	@$(MAKE) verify-bundles
	@$(MAKE) size

size: ## check release bundles against their size budgets
	@over=0; \
	printf "%-16s %10s %10s %8s\n" bundle bytes budget left; \
	while read -r name limit; do \
		case $$name in \#*|"") continue ;; esac; \
		file=$(BUNDLES)/$$name; \
		test -f "$$file" || { \
			echo "$$name was not built"; \
			exit 1; \
		}; \
		size=$$(wc -c < "$$file" | tr -d " "); \
		left=$$((limit - size)); \
		printf "%-16s %10s %10s %8s\n" "$$name" "$$size" "$$limit" "$$left"; \
		test $$size -le $$limit || over=1; \
	done < modules/toolchain/size-budget.txt; \
	test $$over -eq 0 || { \
		echo "one or more bundles exceed their size budget"; \
		exit 1; \
	}

test: ## run JVM unit tests
	$(GRADLE) test

wasi: ## build the wasi sample component and run its programs under wasmtime
	$(GRADLE) :bundles:wasi:wasiTest

browser: ## run Playwright browser tests
	@test -d $(BUNDLES) || { \
		echo "bundles not found; run 'make bundles' first"; \
		exit 1; \
	}
	cd $(WEB) && bunx playwright test $(ARGS)

flake: ## repeat Playwright tests to detect intermittent failures
	@test -d $(BUNDLES) || { \
		echo "bundles not found; run 'make bundles' first"; \
		exit 1; \
	}
	cd $(WEB) && bunx playwright test --repeat-each=$(N) $(ARGS)

typecheck: ## type-check the web application
	cd $(WEB) && bun run typecheck

lint: ## run Java and web linters
	$(GRADLE) lintJava
	cd $(WEB) && bun run lint

SHADERS := modules/lwjgl/core/src/main/glsl
SHADER_DEFINES := COMBINE GENERATE LIGHTING FOG MULTITEXTURE

shaders: ## validate the fixed-function shaders under every feature define
	@for mask in $$(seq 0 31); do \
		flags=; bit=0; \
		for define in $(SHADER_DEFINES); do \
			if [ $$((mask >> bit & 1)) = 1 ]; then flags="$$flags -D$$define"; fi; \
			bit=$$((bit + 1)); \
		done; \
		for shader in $(SHADERS)/*.vert $(SHADERS)/*.frag; do \
			glslangValidator -l $$flags $$shader > /dev/null || { glslangValidator -l $$flags $$shader; exit 1; }; \
		done; \
	done

build-site: ## build the web application for deployment
	cd $(WEB) && bun run build

deploy-private: ## deploy the public site plus release program bundles behind Vercel login (APP=name for one)
	@test -n "$(PROGRAMS)" || { echo "no programs in vendor/"; exit 1; }
	git fetch -q origin site
	@site=$$(git log -1 --format=%s origin/site | sed -n 's/^site \([0-9a-f]\{40\}\)$$/\1/p'); \
	test "$$(git rev-parse HEAD)" = "$$site" || { \
		echo "the public site is at $${site:-an unknown commit}; check that out so the app matches it"; \
		exit 1; \
	}; \
	git diff --quiet HEAD || { echo "commit or stash your changes so the app matches the site"; exit 1; }
	$(GRADLE) -Pflagon.release $(APP_FLAG) listApps $(foreach program,$(or $(APP),$(PROGRAMS)),:vendor:$(program):bundle)
	rm -rf build/private
	mkdir -p build/private
	git archive origin/site | tar -x -C build/private
	for program in $(or $(APP),$(PROGRAMS)); do \
		cp -R modules/bundles/app/build/$$program/flagon/. build/private/flagon/ || exit 1; \
	done
	cp build/apps/apps.json build/private/flagon/
	bun $(WEB)/compress-deploy.ts build/private
	cd build/private && vercel link --yes --project flagon > /dev/null && vercel deploy --yes

dev: ## start the development server on port 5273
	cd $(WEB) && bun run dev

serve: ## serve the built site with its proxy
	cd $(WEB) && bun run proxy -- --root dist

check: ## run the same checks used by CI
	@$(MAKE) bundles
	@$(MAKE) lint
	@$(MAKE) typecheck
	@$(MAKE) test
	@$(MAKE) browser

report: ## open the latest Playwright report
	cd $(WEB) && bunx playwright show-report

merge-reports: ## merge sharded Playwright reports
	cd $(WEB) && bunx playwright merge-reports --reporter html ./blob-report

watch: ## watch the current pull request's GitHub checks
	gh pr checks --watch --interval 30

version: ## set the project version (VERSION=1.2.3)
	@test -n "$(VERSION)" || { \
		echo "usage: make version VERSION=1.2.3"; \
		exit 1; \
	}
	sed -i.bak 's/^version = .*/version = $(VERSION)/' gradle.properties
	rm -f gradle.properties.bak

release: ## create and push a release tag (VERSION=1.2.3)
	@test -n "$(VERSION)" || { \
		echo "usage: make release VERSION=1.2.3"; \
		exit 1; \
	}
	@test "$$(git rev-parse --abbrev-ref HEAD)" = main || { \
		echo "release must be created from main"; \
		exit 1; \
	}
	@test -z "$$(git status --porcelain)" || { \
		echo "working tree is not clean"; \
		exit 1; \
	}
	git pull --ff-only
	@$(MAKE) version VERSION=$(VERSION)-SNAPSHOT
	git commit -am "$(VERSION)-SNAPSHOT"
	git tag "v$(VERSION)"
	git push origin main "v$(VERSION)"

publish: ## publish Gradle artifacts to the package registry
	$(GRADLE) publish

standalone: ## build examples/standalone, a project of its own, against the artifacts installed in Maven local
	$(GRADLE) publishToMavenLocal
	$(GRADLE) -p examples/standalone bundle
	test -s examples/standalone/build/flagon/wasm/standalone.wasm

clean: ## remove generated build and test output
	$(GRADLE) clean
# the java language server still writes classes into target/
	find . -type d -name target -not -path './web/node_modules/*' -prune -exec rm -rf {} +
	rm -rf \
		$(BUNDLES) \
		$(WEB)/dist \
		$(WEB)/test-results \
		$(WEB)/playwright-report \
		$(WEB)/blob-report
