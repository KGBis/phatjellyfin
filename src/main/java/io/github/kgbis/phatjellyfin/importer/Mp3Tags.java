package io.github.kgbis.phatjellyfin.importer;

import lombok.Getter;

import java.util.Arrays;
import java.util.stream.Collectors;

@Getter
public enum Mp3Tags {

	// @formatter:off
	ALBUM_TAG("album", "JF_ALBUM", "ALBUM"),
	ALBUMARTIST_TAG("albumartist", "JF_ALBUMARTIST", "ALBUMARTIST"),
	ARTIST_TAG("artist", "JF_ARTIST", "ARTIST"),
	COMMENT_TAG("comment", "COMMENT", null),
	GENRE_TAG("genre", "GENRE", null),
	TITLE_TAG("title", "JF_TITLE", "TITLE"),
	TRACK_TAG("track", "TRACK", null),
	YEAR_TAG("year", "YEAR", null),
	ALL_TAG("all", null, null);
	/*
	Tags:
	album -> JF_ALBUM or ALBUM
	albumartist -> JF_ALBUMARTIST or ALBUMARTIST
	artist -> JF_ARTIST or ARTIST
	comment -> COMMENT
	genre -> GENRE
	title -> JF_TITLE or TITLE
	track -> TRACK
	year -> YEAR
	all -> all of the above
	 */
	// @formatter:on

	private final String argument;

	private final String fallback;

	private final String mainTag;

	Mp3Tags(String argument, String mainTag, String fallack) {
		this.argument = argument;
		this.mainTag = mainTag;
		this.fallback = fallack;
	}

	public static String getArguments() {
		return Arrays.stream(Mp3Tags.values())
			.filter(mp3Tags -> !mp3Tags.argument.equalsIgnoreCase("all"))
			.map(tag -> "'%s'".formatted(tag.argument))
			.collect(Collectors.joining(", "));
	}

	public static boolean isValidArgument(String argument) {
		return Arrays.stream(values()).anyMatch(tag -> tag.argument.equalsIgnoreCase(argument));
	}

}
