/*
 *  Copyright 2026 Alexey Andreev.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
"use strict";

function offer(event, time) {
    let fire = teavm_javaMethod("org.teavm.runtime.EventQueue", "run(Lorg/teavm/runtime/EventQueue$Event;)V");
    if (time < 0) {
        // flagon: the event starts a thread
        fire = $rt_threadStarter(fire);
    }
    let run = () => {
        if ($rt_exited()) {
            return;
        }
        try {
            fire(event);
        } catch (e) {
            // System.exit was called by this event: there's no JS caller to report to, so just stop
            if (!$rt_exited()) {
                throw e;
            }
        }
    };
    let delay = time - teavm_globals.Date.now();
    if (delay > 0) {
        // Node.js returns a Timeout object, which converts to a numeric id that clearTimeout accepts
        return teavm_globals.setTimeout(run, delay) | 0;
    }
    // flagon: browsers hold nested timers for 4 ms, so due events go through a port, under negative ids
    let due = teavm_globals.globalThis.$flagon_due;
    if (!due) {
        let events = new teavm_globals.Map();
        let take = id => {
            let run = events.get(id);
            if (run) {
                events.delete(id);
                run();
            }
        };
        let post = teavm_globals.globalThis.setImmediate;
        if (post) {
            due = { events: events, last: 0, post: id => post(take, id) };
        } else {
            let channel = new teavm_globals.MessageChannel();
            channel.port1.onmessage = message => take(message.data);
            due = { events: events, last: 0, post: id => channel.port2.postMessage(id) };
        }
        teavm_globals.globalThis.$flagon_due = due;
    }
    due.last = due.last === -0x80000000 ? -1 : due.last - 1;
    due.events.set(due.last, run);
    due.post(due.last);
    return due.last;
}

function kill(id) {
    let due = teavm_globals.globalThis.$flagon_due;
    if (id >= 0 || !due) {
        teavm_globals.clearTimeout(id);
    } else {
        due.events.delete(id);
    }
}
