package com.ramuked.distributedsystems.distributeddocumentsearch.cluster.management;

public interface OnElectionCallback {
    public void onElectedToBeLeader();
    public void onWorker();
}
