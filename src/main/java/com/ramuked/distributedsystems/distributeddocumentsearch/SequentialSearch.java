package com.ramuked.distributedsystems.distributeddocumentsearch;


import com.ramuked.distributedsystems.distributeddocumentsearch.model.DocumentData;
import com.ramuked.distributedsystems.distributeddocumentsearch.search.TFIDF;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class SequentialSearch {

	public static final String BOOKS_DIRECTORY = "src/main/resources/books";
	public static final String SEARCH_QUERY_1 = "The best detective that catches many criminals using his deductive methods";
	public static final String SEARCH_QUERY_2 = "Alice had fun";
	public static void main(String[] args) throws FileNotFoundException {
		File documentsDirectory = new File(BOOKS_DIRECTORY);
		List<String> documents = Arrays.stream(documentsDirectory.list()).map(documentName -> BOOKS_DIRECTORY+"/"+documentName)
				.toList();
		List<String> terms = TFIDF.getWordsFromLine(SEARCH_QUERY_2);
		findMostRelevantDocuments(documents, terms);

	}

	private static void findMostRelevantDocuments(List<String> documents, List<String> terms) throws FileNotFoundException {
		Map<String, DocumentData> documentDataMap = new HashMap<>();
		for(String document : documents){
			BufferedReader bufferedReader = new BufferedReader(new FileReader(document));
			List<String> lines = bufferedReader.lines().toList();
			List<String> words = TFIDF.getWordsFromDocument(lines);
			DocumentData documentData = TFIDF.createDocumentData(words, terms);
			documentDataMap.put(document, documentData);
		}

		Map<Double, List<String>> documentByScore = TFIDF.getDocumentsSortedByScore(terms, documentDataMap);
		printResults(documentByScore);
	}

	private static  void printResults(Map<Double, List<String>> documentsByScore){
		for(Map.Entry<Double, List<String>> docScorePair : documentsByScore.entrySet()){
			double score = docScorePair.getKey();
			for(String document : docScorePair.getValue()){
				System.out.printf("Book : %s - Score : %f \n", document.split("/")[4], score);
			}
		}
	}

}
