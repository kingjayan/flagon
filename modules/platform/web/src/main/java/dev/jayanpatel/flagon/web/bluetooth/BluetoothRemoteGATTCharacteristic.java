package dev.jayanpatel.flagon.web.bluetooth;

import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSPromise;
import org.teavm.jso.core.JSUndefined;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.EventListener;
import org.teavm.jso.dom.events.EventTarget;
import org.teavm.jso.dom.events.Registration;
import org.teavm.jso.typedarrays.ArrayBufferView;
import org.teavm.jso.typedarrays.DataView;

public interface BluetoothRemoteGATTCharacteristic extends EventTarget {
    @JSProperty
    String getUuid();

    @JSProperty
    BluetoothRemoteGATTService getService();

    @JSProperty
    BluetoothCharacteristicProperties getProperties();

    @JSProperty
    DataView getValue();

    JSPromise<DataView> readValue();

    JSPromise<JSUndefined> writeValueWithResponse(ArrayBufferView value);

    JSPromise<JSUndefined> writeValueWithoutResponse(ArrayBufferView value);

    JSPromise<BluetoothRemoteGATTCharacteristic> startNotifications();

    JSPromise<BluetoothRemoteGATTCharacteristic> stopNotifications();

    default Registration onCharacteristicValueChanged(EventListener<Event> listener) {
        return onEvent("characteristicvaluechanged", listener);
    }
}
