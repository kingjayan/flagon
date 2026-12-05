import"./modulepreload-polyfill-B5Qt9EMX.js";import{e as v,L as Ue,s as Ke}from"./log-Bbs2-eoX.js";import{a as We,s as qe}from"./storage-CtrPMM0h.js";function Be(t,a,m={}){const i={tab:"	",indentOn:/[({[]$/,moveToNewLine:/^[)}\]]/,spellcheck:!1,catchTab:!0,preserveIdent:!0,addClosing:!0,history:!0,window:globalThis.window,autoclose:{open:`([{'"`,close:`)]}'"`},...m},l=i.window,c=l.document,g=[],h=new Set,E=[];let d=-1,q=t.getRootNode().activeElement===t,u=()=>{},o,b=!1;t.setAttribute("contenteditable","plaintext-only"),t.setAttribute("spellcheck",i.spellcheck?"true":"false"),t.style.outline="none",t.style.overflowWrap="break-word",t.style.overflowY="auto",t.style.whiteSpace="pre-wrap";const S=(e,n)=>{a(e,n)},L=l.navigator.userAgent.match(/Firefox\/([0-9]+)\./),M=L?parseInt(L[1]):0;let j=!1;(t.contentEditable!=="plaintext-only"||M>=136)&&(j=!0),j&&t.setAttribute("contenteditable","true");const te=we(()=>{const e=T();S(t,e),C(e)},30);let $=!1;const R=e=>!ge(e)&&!be(e)&&e.key!=="Meta"&&e.key!=="Control"&&e.key!=="Alt"&&!e.key.startsWith("Arrow"),ne=we(e=>{R(e)&&(I(),$=!1)},300),B=(e,n)=>{g.push([e,n]),t.addEventListener(e,n)};B("keydown",e=>{e.defaultPrevented||(o=O(),i.preserveIdent?ve(e):me(e),i.catchTab&&Re(e),i.addClosing&&$e(e),i.history&&(Ie(e),R(e)&&!$&&(I(),$=!0)),j&&!He(e)&&C(T()))}),B("keyup",e=>{e.defaultPrevented||e.isComposing||(b&&Oe(),o!==O()&&te(),ne(e),u(O()))}),B("focus",e=>{q=!0}),B("blur",e=>{q=!1}),B("paste",e=>{I(),Pe(e),I(),u(O())}),B("cut",e=>{I(),De(e),I(),u(O())});function T(){const{anchorNode:e,anchorOffset:n,focusNode:r,focusOffset:s}=_();if(!e||!r)throw"error1";const p=ue(e,n),w=ue(r,s);return{start:p,end:w,dir:p<=w?"->":"<-"}}function ue(e,n){if(!t.contains(e))return t.compareDocumentPosition(e)&Node.DOCUMENT_POSITION_FOLLOWING?O().length:0;const r=c.createRange();return r.selectNodeContents(t),r.setEnd(e,n),r.toString().length}function C(e){const n={...e},r=_();let s,p=0,w,x=0;if(n.dir||(n.dir="->"),n.start<0&&(n.start=0),n.end<0&&(n.end=0),n.dir=="<-"){const{start:y,end:N}=n;n.start=N,n.end=y}let A=0;_e(t,y=>{if(y.nodeType!==Node.TEXT_NODE)return;const N=(y.nodeValue||"").length;if(A+N>n.start&&(s||(s=y,p=n.start-A),A+N>n.end))return w=y,x=n.end-A,"stop";A+=N}),s||(s=t,p=t.childNodes.length),w||(w=t,x=t.childNodes.length),n.dir=="<-"&&([s,p,w,x]=[w,x,s,p]);{const y=pe(s);if(y){const H=c.createTextNode("");y.parentNode?.insertBefore(H,y),s=H,p=0}const N=pe(w);if(N){const H=c.createTextNode("");N.parentNode?.insertBefore(H,N),w=H,x=0}}r.setBaseAndExtent(s,p,w,x),t.normalize()}function pe(e){for(;e&&e!==t;){if(e.nodeType===Node.ELEMENT_NODE){const n=e;if(n.getAttribute("contenteditable")=="false")return n}e=e.parentNode}}function Ae(){const e=_().getRangeAt(0),n=c.createRange();return n.selectNodeContents(t),n.setEnd(e.startContainer,e.startOffset),n.toString()}function fe(){const e=_().getRangeAt(0),n=c.createRange();return n.selectNodeContents(t),n.setStart(e.endContainer,e.endOffset),n.toString()}function ve(e){if(e.key==="Enter"){const n=Ae(),r=fe();let[s]=je(n),p=s;if(i.indentOn.test(n)&&(p+=i.tab),p.length>0?(D(e),e.stopPropagation(),P(`
`+p)):me(e),p!==s&&i.moveToNewLine.test(r)){const w=T();P(`
`+s),C(w)}}}function me(e){if(j&&e.key==="Enter")if(D(e),e.stopPropagation(),fe()==""){P(`

`);const n=T();n.start=--n.end,C(n),b=!0}else P(`
`)}function Oe(){const e=O();if(!e.endsWith(`
`)){b=!1;return}if(!_().isCollapsed)return;const n=T();n.start!==e.length-1||e[e.length-2]===`
`||(C({start:e.length-1,end:e.length}),c.execCommand("delete"),C(n),b=!1)}function $e(e){const n=i.autoclose.open,r=i.autoclose.close;if(!(e.metaKey||e.ctrlKey&&!e.altKey)&&e.key.length===1&&n.includes(e.key)){D(e);const s=T(),p=s.start==s.end?"":_().toString();P(e.key+p+(r[n.indexOf(e.key)]??"")),s.start++,s.end++,C(s)}}function Re(e){e.key==="Tab"&&(D(e),e.shiftKey?he(!1):_().toString().includes(`
`)?he(!0):P(i.tab))}function he(e){const n=O(),r=T(),s=Math.min(r.start,r.end);let p=Math.max(r.start,r.end);p>s&&n[p-1]===`
`&&p--;const w=n.lastIndexOf(`
`,s-1)+1;let x=n.indexOf(`
`,p);x<0&&(x=n.length);const A=n.slice(w,x).split(`
`),y=A.map(k=>e?i.tab.length:-Math.min(i.tab.length,/^[ \t]*/.exec(k)[0].length));if(y.every(k=>k===0))return;const N=A.map((k,J)=>e?i.tab+k:k.slice(-y[J])).join(`
`),H=k=>{let J=w,Y=0;for(let F=0;F<A.length;F++){const ye=J+A[F].length;if(k<=ye){const Se=k-J;return e?k+Y+(Se>0?y[F]:0):k+Y-Math.min(Se,-y[F])}Y+=y[F],J=ye+1}return k+Y};C({start:w,end:x}),P(N),C({start:H(r.start),end:H(r.end),dir:r.dir})}function Ie(e){if(ge(e)){D(e),$&&(I(),$=!1),d--;const n=E[d];n&&(t.innerHTML=n.html,C(n.pos)),d<0&&(d=0)}if(be(e)){D(e),d++;const n=E[d];n&&(t.innerHTML=n.html,C(n.pos)),d>=E.length&&d--}}function I(){if(!q)return;const e=t.innerHTML,n=T(),r=E[d];if(r&&r.html===e&&r.pos.start===n.start&&r.pos.end===n.end)return;d++,E[d]={html:e,pos:n},E.splice(d+1);const s=300;d>s&&(d=s,E.splice(0,1))}function Pe(e){if(e.defaultPrevented)return;D(e);const n=(e.originalEvent??e).clipboardData.getData("text/plain").replace(/\r\n?/g,`
`),r=T();P(n),S(t),C({start:Math.min(r.start,r.end)+n.length,end:Math.min(r.start,r.end)+n.length,dir:"<-"})}function De(e){if(e.defaultPrevented)return;const n=_();if(n.isCollapsed)return;const r=T();(e.originalEvent??e).clipboardData.setData("text/plain",n.toString()),c.execCommand("delete"),S(t),C({start:Math.min(r.start,r.end),end:Math.min(r.start,r.end),dir:"<-"}),D(e)}function _e(e,n){const r=[];e.firstChild&&r.push(e.firstChild);let s=r.pop();for(;s&&n(s)!=="stop";)s.nextSibling&&r.push(s.nextSibling),s.firstChild&&r.push(s.firstChild),s=r.pop()}function re(e){return e.metaKey||e.ctrlKey}function ge(e){return re(e)&&!e.shiftKey&&oe(e)==="Z"}function be(e){return re(e)&&e.shiftKey&&oe(e)==="Z"}function He(e){return re(e)&&oe(e)==="C"}function oe(e){let n=e.key||e.keyCode||e.which;if(n)return(typeof n=="string"?n:String.fromCharCode(n)).toUpperCase()}function P(e){e=e.replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;").replace(/"/g,"&quot;").replace(/'/g,"&#039;"),c.execCommand("insertHTML",!1,e)}function we(e,n){let r=0;return(...s)=>{l.clearTimeout(r),h.delete(r),r=l.setTimeout(()=>{h.delete(r),e(...s)},n),h.add(r)}}function je(e){let n=e.length-1;for(;n>=0&&e[n]!==`
`;)n--;n++;let r=n;for(;r<e.length&&/[ \t]/.test(e[r]);)r++;return[e.substring(n,r)||"",n,r]}function O(){return t.textContent||""}function D(e){e.preventDefault()}function _(){return t.getRootNode().getSelection()}return{updateOptions(e){Object.assign(i,e),t.setAttribute("spellcheck",i.spellcheck?"true":"false")},updateCode(e,n=!0){t.textContent=e,S(t),n&&u(e)},onUpdate(e){u=e},toString:O,save:T,restore:C,recordHistory:I,destroy(){for(let[e,n]of g)t.removeEventListener(e,n);for(const e of h)l.clearTimeout(e);h.clear()}}}const xe=new Set("abstract assert boolean break byte case catch char class const continue default do double else enum extends false final finally float for goto if implements import instanceof int interface long native new null package permits private protected public record return sealed short static strictfp super switch synchronized this throw throws transient true try var void volatile while yield".split(" ")),Fe="System out err println print printf format String StringBuilder append toString length charAt substring equals hashCode Math abs max min sqrt pow random Integer Long Double Float Boolean Character Object Arrays asList sort stream Collections List ArrayList Map HashMap Set HashSet Optional Iterator Comparator Thread Runnable sleep start join currentTimeMillis nanoTime Exception RuntimeException IllegalArgumentException IllegalStateException InterruptedException Override FunctionalInterface main args size add get put remove contains isEmpty forEach filter map collect toList".split(" "),ze=/(\/\/[^\n]*|\/\*[\s\S]*?(?:\*\/|$))|("""[\s\S]*?(?:"""|$)|"(?:\\.|[^"\\\n])*"?|'(?:\\.|[^'\\\n])*'?)|(@[A-Za-z_]\w*)|\b(0[xX][\da-fA-F_]+[lL]?|0[bB][01_]+[lL]?|\d[\d_]*(?:\.[\d_]*)?(?:[eE][+-]?\d+)?[lLfFdD]?)|([A-Za-z_$][\w$]*)/g,Q=t=>t.replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;"),V=(t,a)=>`<span class="${t}">${Q(a)}</span>`;function Ze(t){let a="",m=0;for(const i of t.matchAll(ze)){a+=Q(t.slice(m,i.index));const[l,c,g,h,E,d]=i;c?a+=V("comment",l):g?a+=V("string",l):h||E?a+=V("literal",l):d&&xe.has(d)?a+=V("keyword",l):d&&/^[A-Z]/.test(d)?a+=V("type",l):a+=Q(l),m=i.index+l.length}return a+Q(t.slice(m))}function Je(t,a,m=8){const i=new Set([...xe,...Fe]);for(const[g]of t.matchAll(/[A-Za-z_$][\w$]{2,}/g))i.add(g);const l=a.toLowerCase(),c=[...i].filter(g=>g!==a&&g.toLowerCase().startsWith(l));return c.sort((g,h)=>+!h.startsWith(a)-+!g.startsWith(a)||g.length-h.length||g.localeCompare(h)),c.slice(0,m)}function Ve(t,a,m,i){let l=[],c=0,g=0;function h(){l=[],a.hidden=!0,t.removeAttribute("aria-activedescendant")}function E(o){c=o;for(const[b,S]of[...a.children].entries())S.setAttribute("aria-selected",String(b===o));t.setAttribute("aria-activedescendant",`completion-${o}`)}function d(o){const b=u.save(),S=u.toString(),L=/[A-Za-z_$][\w$]*$/.exec(S.slice(0,b.start))?.[0]??"";if(l=b.start===b.end&&(o||L.length>=2)?Je(S,L):[],l.length===0){h();return}g=b.start-L.length,a.replaceChildren(...l.map((te,$)=>{const R=document.createElement("li");return R.id=`completion-${$}`,R.role="option",R.textContent=te,R.addEventListener("mousedown",ne=>{ne.preventDefault(),q($)}),R}));const M=getSelection().getRangeAt(0).getClientRects()[0],j=t.parentElement.getBoundingClientRect();M&&(a.style.left=`${M.left-j.left}px`,a.style.top=`${M.bottom-j.top+2}px`),a.hidden=!1,E(0)}function q(o){const b=l[o],S=u.save(),L=u.toString();u.recordHistory(),u.updateCode(L.slice(0,g)+b+L.slice(S.end));const M=g+b.length;u.restore({start:M,end:M}),u.recordHistory(),h()}t.addEventListener("keydown",o=>{(o.ctrlKey||o.metaKey)&&o.key==="Enter"?(o.preventDefault(),h(),i()):o.ctrlKey&&o.key===" "?(o.preventDefault(),d(!0)):l.length>0&&(o.key==="ArrowDown"||o.key==="ArrowUp")?(o.preventDefault(),E((c+(o.key==="ArrowDown"?1:l.length-1))%l.length)):l.length>0&&(o.key==="Enter"||o.key==="Tab")?(o.preventDefault(),q(c)):o.key==="Escape"&&(l.length>0?h():u.updateOptions({catchTab:!1}))}),t.addEventListener("keyup",o=>{o.key!=="Escape"&&o.key!=="Tab"&&u.updateOptions({catchTab:!0})}),t.addEventListener("blur",()=>{u.updateOptions({catchTab:!0}),h()}),t.addEventListener("input",o=>{o instanceof InputEvent&&o.inputType==="insertText"?d(!1):h()});const u=Be(t,o=>{o.innerHTML=Ze(o.textContent??"")},{tab:"    ",indentOn:/[({[]$/,moveToNewLine:/^[)}\]]/});return u.onUpdate(m),t.style.whiteSpace="pre",t.style.overflowWrap="normal",{get value(){return u.toString()},set value(o){u.updateCode(o)},selectLine(o){const b=u.toString().split(`
`),S=b.slice(0,o-1).reduce((L,M)=>L+M.length+1,0);t.focus(),u.restore({start:S,end:S+(b[o-1]?.length??0)})}}}const de=[{name:"Hello",code:`public class Main {
    public static void main(String[] args) {
        System.out.println("Hello from Java, compiled in your browser.");
    }
}
`},{name:"Records and streams",code:`import java.util.Comparator;
import java.util.List;

public class Main {
    record Planet(String name, double au) {}

    public static void main(String[] args) {
        var planets = List.of(
                new Planet("Mercury", 0.39), new Planet("Venus", 0.72), new Planet("Earth", 1.0),
                new Planet("Mars", 1.52), new Planet("Jupiter", 5.2));
        planets.stream()
                .filter(planet -> planet.au() > 0.5)
                .sorted(Comparator.comparingDouble(Planet::au).reversed())
                .forEach(planet -> System.out.println(planet.name() + " " + planet.au() + " AU"));
    }
}
`},{name:"Sealed types and switch",code:`public class Main {
    sealed interface Shape permits Circle, Square {}

    record Circle(double radius) implements Shape {}

    record Square(double side) implements Shape {}

    static double area(Shape shape) {
        return switch (shape) {
            case Circle circle -> Math.PI * circle.radius() * circle.radius();
            case Square square -> square.side() * square.side();
        };
    }

    public static void main(String[] args) {
        for (Shape shape : new Shape[] {new Circle(1), new Square(2)}) {
            System.out.println(shape + " has area " + area(shape));
        }
    }
}
`},{name:"Threads",code:`public class Main {
    public static void main(String[] args) throws InterruptedException {
        Thread worker = new Thread(() -> {
            for (int tick = 1; tick <= 3; tick++) {
                System.out.println("worker tick " + tick);
                try {
                    Thread.sleep(250);
                } catch (InterruptedException stopped) {
                    return;
                }
            }
        });
        worker.start();
        System.out.println("main waits for the worker");
        worker.join();
        System.out.println("worker done");
    }
}
`}],Ce="/flagon/playground/",Ee=64*1024,ke=1e4,se=2e3,Ne="flagon:playground:source",ee="__FlagonRun",Ge=`final class ${ee} {
    public static void main(String[] args) throws InterruptedException {
        int code = 0;
        try {
            Main.main(args);
        } catch (Throwable thrown) {
            System.err.print("Exception in thread \\"main\\" ");
            thrown.printStackTrace();
            code = 1;
        }
        // new threads count only once running
        do {
            Thread.sleep(10);
        } while (Thread.activeCount() > 1);
        System.exit(code);
    }
}
`,f={app:v("#app"),state:v("#state"),code:v("#code"),gutter:v("#gutter"),run:v("#run"),stop:v("#stop"),examples:v("#example"),problems:v("#problems")},U=new Ue(v("#log"),se);let ie="loading",z,X,le,ae=0,Le=0,Te=0;const K=Ve(f.code,v("#completions"),()=>{Xe(),qe("local",Ne,K.value)},Me);function W(t){ie=t,f.app.dataset.state=t,f.state.textContent=t,f.state.setAttribute("aria-label",`state: ${t}`),f.run.disabled=t==="loading"||t==="compiling",f.stop.disabled=t!=="running"}function Z(t){U.append(t,"error"),W("failed")}function Xe(){const t=K.value.split(`
`).length;Te!==t&&(Te=t,f.gutter.textContent=Array.from({length:t},(a,m)=>m+1).join(`
`)),f.gutter.scrollTop=f.code.scrollTop}function Ye(t,a,m,i){const l=document.createElement("li"),c=document.createElement("button");c.type="button",c.className=i?"error":"warn",c.textContent=`${t}:${a} ${m}`,c.addEventListener("click",()=>K.selectLine(t)),l.append(c),f.problems.append(l)}function ce(){clearTimeout(le),le=void 0,X?.terminate(),X=void 0}function G(t){X&&(ce(),t&&U.append(t,"warn"),W("exited"))}function Qe(t){W("running"),ae=0;const a=new Worker(new URL("/assets/program.worker-Ba3b3YDL.js",import.meta.url),{type:"module"});X=a,le=window.setTimeout(()=>G(`stopped after ${ke/1e3} s`),ke),a.addEventListener("message",m=>{if(X!==a)return;const i=m.data;if(i.kind==="lines"){for(const l of i.lines)U.append(l.text,l.error?"error":void 0);ae+=i.lines.length,ae>=se&&G(`stopped after ${se} lines`)}else i.kind==="exited"?G(i.code===0?void 0:`exit code ${i.code}`):(ce(),Z(i.message))}),a.addEventListener("error",m=>{ce(),Z(m.message||"the program could not start")}),a.postMessage({code:t.slice().buffer},[])}function Me(){if(!(!z||ie==="loading"||ie==="compiling")){if(K.value.length>Ee){Z(`the source is over ${Ee/1024} KB`);return}G(),U.clear(),f.problems.replaceChildren(),W("compiling"),Le+=1,z.postMessage({id:String(Le),command:"compile",files:[{path:"Main.java",content:K.value},{path:`${ee}.java`,content:Ge}],options:{outputName:"app",mainClass:ee}},[])}}function et(t){switch(t.command){case"initialized":z.postMessage({id:"classlib",command:"load-classlib",url:`${Ce}compile-classlib-teavm.bin`,runtimeUrl:`${Ce}runtime-classlib-teavm.bin`},[]);return;case"ok":W("ready");return;case"error":Z(t.text);return;case"compiler-diagnostic":case"diagnostic":{const a=t.severity.toLowerCase()==="error";if(t.command==="compiler-diagnostic"&&t.fileName.includes(ee)){U.append("Main.java needs a class named Main with a main method","error");return}const m=t.command==="compiler-diagnostic"?t.columnNumber:0;t.lineNumber>0&&Ye(t.lineNumber,m,t.message,a),U.append(t.lineNumber>0?`Main.java:${t.lineNumber}: ${t.message}`:t.message,a?"error":"warn");return}case"compilation-complete":t.status==="successful"&&t.script?Qe(t.script):W("failed");return}}function tt(){if(!Ke()){Z("this browser has no WASM-GC support, which the compiler needs");return}U.append("loading javac and TeaVM"),z=new Worker(new URL("/assets/compiler.worker-b4qRIsJ7.js",import.meta.url),{type:"module"}),z.addEventListener("message",t=>et(t.data)),z.addEventListener("error",t=>Z(t.message||"the compiler could not start"))}for(const[t,a]of de.entries())f.examples.add(new Option(a.name,String(t)));f.examples.addEventListener("change",()=>{const t=de[Number(f.examples.value)];t&&(K.value=t.code),f.examples.value=""});f.code.addEventListener("scroll",()=>{f.gutter.scrollTop=f.code.scrollTop});f.run.addEventListener("click",Me);f.stop.addEventListener("click",()=>G("stopped"));K.value=We("local",Ne)??de[0].code;W("loading");tt();
//# sourceMappingURL=playground-Bnfqf5TF.js.map
