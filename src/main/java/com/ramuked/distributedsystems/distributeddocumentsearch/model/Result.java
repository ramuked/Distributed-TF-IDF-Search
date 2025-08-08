package com.ramuked.distributedsystems.distributeddocumentsearch.model;

import com.ramuked.distributedsystems.distributeddocumentsearch.search.TFIDF;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Result implements Serializable {

    private final Map<String, DocumentData> documentDataMap = new HashMap<>();

    public void addDocumentData(String document, DocumentData documentData){
        this.documentDataMap.put(document, documentData);
    }

    public Map<String, DocumentData> getDocumentToDocumentData(){
        return Collections.unmodifiableMap(documentDataMap);
    }


}
