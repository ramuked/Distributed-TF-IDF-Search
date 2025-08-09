package com.ramuked.distributedsystems.distributeddocumentsearch.model;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class DocumentData implements Serializable {
    private Map<String, Double> termToFrequency = new HashMap<>();

    public void putTermFrequency(String term, double termFrequency){
        termToFrequency.put(term, termFrequency);
    }

    public Map<String, Double> getTermFrequency(){
        return Collections.unmodifiableMap(termToFrequency);
    }
    public double getFrequency(String term){
        return termToFrequency.getOrDefault(term, 0.0);
    }
}
