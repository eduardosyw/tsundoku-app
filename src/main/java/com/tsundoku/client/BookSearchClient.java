package com.tsundoku.client;

import java.util.List;

import com.tsundoku.dto.BookSearchResult;

/** Fonte principal: além do ISBN, também procura pelo título. */
public interface BookSearchClient extends IsbnSearchClient {

	/** @throws BookSearchException se a fonte não responder */
	List<BookSearchResult> searchByTitle(String title);

}
