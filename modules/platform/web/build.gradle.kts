plugins {
    id("flagon.java")
}

description = "JSO bindings for WebCodecs, WebTransport, WebRTC, Web Bluetooth, WebUSB and IndexedDB"

dependencies {
    api(libs.teavm.jso)
    api(libs.teavm.jso.apis)
    api(libs.teavm.interop)
}
