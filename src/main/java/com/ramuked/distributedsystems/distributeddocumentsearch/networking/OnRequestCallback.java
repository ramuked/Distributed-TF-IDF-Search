package com.ramuked.distributedsystems.distributeddocumentsearch.networking;

public interface OnRequestCallback {
    byte[] handleRequest(byte[] requestPayload);
    String getEndpoint();
}
