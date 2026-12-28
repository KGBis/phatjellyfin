/*
 * PhatJellyfin
 * Copyright (C) 2026 Enrique García (https://github.com/KGBis)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package io.github.kgbis.phatjellyfin.action.importer;

import io.github.kgbis.phatjellyfin.action.AbstractCommandExecutor;
import io.github.kgbis.phatjellyfin.action.importer.model.AlbumMatchingResult;
import io.github.kgbis.phatjellyfin.action.importer.model.AlbumToUpdate;
import io.github.kgbis.phatjellyfin.action.importer.model.JellyfinMetadata;
import io.github.kgbis.phatjellyfin.action.importer.model.MusicKey;
import io.github.kgbis.phatjellyfin.action.importer.model.ScannedFile;
import io.github.kgbis.phatjellyfin.action.importer.model.TrackMetadata;
import io.github.kgbis.phatjellyfin.action.importer.model.TrackToUpdate;
import io.github.kgbis.phatjellyfin.action.importer.model.UnmatchedAlbumToDiscard;
import io.github.kgbis.phatjellyfin.client.JellyfinClient;
import io.github.kgbis.phatjellyfin.client.model.Artist;
import io.github.kgbis.phatjellyfin.client.model.Item;
import io.github.kgbis.phatjellyfin.config.ConfigManager;
import io.github.kgbis.phatjellyfin.output.Console;
import io.github.kgbis.phatjellyfin.output.MessageManager;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.StopWatch;
import org.jspecify.annotations.NonNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static io.github.kgbis.phatjellyfin.client.JellyfinClient.ITEMS_ARTIST_ALBUM_QUERYPARAMS;
import static io.github.kgbis.phatjellyfin.client.JellyfinClient.ITEMS_TRACKS_QUERYPARAMS;
import static io.github.kgbis.phatjellyfin.output.MessageManager.MATCHING_TRACKS;

@Singleton
@Slf4j
public class JellyfinMatcher {

	private final ArtistHelper artistHelper;

	private final ConfigManager configManager;

	private final Console console;

	private final JellyfinClient jellyfinClient;

	private final Matcher matcher;

	private final MessageManager messageManager;

	private List<String> libraryPaths;

	@Inject
	public JellyfinMatcher(ConfigManager configManager, Console console, MessageManager messageManager,
			JellyfinClient jellyfinClient, Matcher matcher, ArtistHelper artistHelper) {
		this.configManager = configManager;
		this.console = console;
		this.messageManager = messageManager;
		this.jellyfinClient = jellyfinClient;
		this.matcher = matcher;
		this.artistHelper = artistHelper;
	}

	/**
	 * Matches scanned library data with the data gathered from Jellyfin
	 * @param preparedLibrary Map of scanned tracks grouped by album
	 * @return Albums and tracks to update
	 */
	public Map<MusicKey, AlbumToUpdate> matchAgainstJellyfin(Map<MusicKey, List<ScannedFile>> preparedLibrary) {
		// initialize data structure
		Map<MusicKey, AlbumToUpdate> albumsToUpdateMap = new HashMap<>();
		List<UnmatchedAlbumToDiscard> unmatchedAlbumsToDiscard = new ArrayList<>();

		// Jellyfin library paths
		libraryPaths = configManager.current().getLibraryPaths();

		for (Map.Entry<MusicKey, List<ScannedFile>> entry : preparedLibrary.entrySet()) {
			// Get tracks from Jellyfin
			AlbumMatchingResult albumToUpdate = getMatchingAlbumAndTracks(entry.getKey(), entry.getValue());

			if (albumToUpdate instanceof AlbumToUpdate toUpdate) {
				albumsToUpdateMap.put(entry.getKey(), toUpdate);
			}
			else {
				unmatchedAlbumsToDiscard.add((UnmatchedAlbumToDiscard) albumToUpdate);
			}
		}

		console.clearCurrentLine();
		printMatchingSummary(albumsToUpdateMap, unmatchedAlbumsToDiscard);

		return albumsToUpdateMap;
	}

	private void printMatchingSummary(Map<MusicKey, AlbumToUpdate> albumsToUpdateMap,
			List<UnmatchedAlbumToDiscard> unmatchedAlbumsToDiscard) {
		// Albums not matching
		int albumsNotMatching = unmatchedAlbumsToDiscard.size();

		// Tracks from albums not matching
		AtomicInteger atomicTracksNotMatching = new AtomicInteger();
		unmatchedAlbumsToDiscard.forEach(ua -> {
			log.warn("Not matching album (name): {}", ua.getMusicKey().getAlbum());
			atomicTracksNotMatching.getAndAdd(ua.getUnmatchedTracks().size());
		});

		// Matching albums and possibly unmatched tracks
		Collection<AlbumToUpdate> values = albumsToUpdateMap.values();
		int albumsMatching = values.size();
		AtomicInteger atomicTracksMatching = new AtomicInteger();
		values.forEach(toUpdate -> {
			atomicTracksMatching.getAndAdd(toUpdate.getTracks().size());
			atomicTracksNotMatching.getAndAdd(toUpdate.getUnmatchedTracks().size());
			toUpdate.getUnmatchedTracks()
				.forEach(ut -> log.warn("Not matching track {} from {}:", ut.path(),
						ut.metadata().get(JellyfinMetadata.ALBUM)));
		});

		// Print the things
		int tracksNotMatching = atomicTracksNotMatching.get();
		int tracksMatching = atomicTracksMatching.get();
		String s = messageManager.matchingResultMsg(tracksMatching, albumsMatching, tracksNotMatching,
				albumsNotMatching);
		console.println(s);
	}

	/**
	 * Get Album tracks from Jellyfin. Tries to find by album with album artist as
	 * fallback. Then match against the list of scanned files
	 * @param musicKey ALBUMARTIST + ALBUM key to find by.
	 * @param scannedFiles List if scanned files
	 * @return The album with all the matching tracks
	 */
	@SuppressWarnings("java:S2142")
	private AlbumMatchingResult getMatchingAlbumAndTracks(MusicKey musicKey, List<ScannedFile> scannedFiles) {
		try {
			// Get the year from any of the album's tracks
			String albumYear = getAlbumYear(scannedFiles);

			// Find either album or artist
			console.printSameLine(MATCHING_TRACKS.formatted(musicKey.toDisplayString(albumYear)));
			Optional<Item> optionalAlbum = findJellyfinAlbum(musicKey);

			// No results
			if (optionalAlbum.isEmpty()) {
				log.warn("Album not found: {} - {}", musicKey.getAlbumArtists(), musicKey.getAlbum());
				return UnmatchedAlbumToDiscard.builder().musicKey(musicKey).unmatchedTracks(scannedFiles).build();
			}

			Item jellyfinAlbum = optionalAlbum.get();

			// fill artists with their ids
			storeArtistsInMap(musicKey, jellyfinAlbum);

			// get tracks with normalized paths (no library prefix)
			List<Item> jellyfinTracks = normalizeJellyfinTracks(jellyfinAlbum);

			// once all normalized match paths to know if the track should be updated
			List<TrackMetadata> matchingTracks = matchTracks(jellyfinTracks, scannedFiles);

			// get a list of non-matching (always on the same position -track and disc-)
			List<ScannedFile> unmatchedTracks = unmatchedTracks(matchingTracks, scannedFiles);

			// transform the list of TrackMetadata to the Album-Tracks structure
			List<TrackToUpdate> tracksToUpdate = transformMatchingToUpdateTracks(musicKey, matchingTracks);

			// return either an album to update or an album to discard
			return getAlbumMatchingResult(musicKey, scannedFiles, tracksToUpdate, jellyfinAlbum, unmatchedTracks);
		}
		catch (IOException | InterruptedException e) {
			AbstractCommandExecutor.handleInterruptedException(e);
			throw new RuntimeException("Unable to export album: " + musicKey.getAlbum(), e);
		}
	}

	/*
	 * Get a string in the '(yyyy)' format from the first available track year or an empty
	 * string if none
	 */
	private @NonNull String getAlbumYear(List<ScannedFile> scannedFiles) {
		return scannedFiles.stream()
			.map(ScannedFile::year)
			.filter(Objects::nonNull)
			.findFirst()
			.map("(%s) "::formatted)
			.orElse("");
	}

	/*
	 * Return an AlbumToUpdate object if there were tracks to update or an
	 * UnmatchedAlbumToDiscard if none
	 */
	private AlbumMatchingResult getAlbumMatchingResult(MusicKey musicKey, List<ScannedFile> scannedFiles,
			List<TrackToUpdate> tracksToUpdate, Item jellyfinAlbum, List<ScannedFile> unmatchedTracks) {
		if (!tracksToUpdate.isEmpty()) {
			// collect track genres into a set
			Set<String> genres = tracksToUpdate.stream()
				.flatMap(trackToUpdate -> trackToUpdate.getGenres().stream())
				.collect(Collectors.toSet());

			if (genres.isEmpty()) {
				genres = new HashSet<>(jellyfinAlbum.genres());
			}

			TrackToUpdate sampleTrack = tracksToUpdate.getFirst();
			return AlbumToUpdate.builder()
				.jellyfinId(jellyfinAlbum.id())
				.title(sampleTrack.getAlbum())
				.albumArtists(musicKey.getAlbumArtists())
				.tracks(tracksToUpdate)
				.productionYear(sampleTrack.getYear())
				.genres(genres)
				.tags(jellyfinAlbum.tags())
				.providerIds(jellyfinAlbum.providerIds())
				.unmatchedTracks(unmatchedTracks)
				.build();
		}

		return UnmatchedAlbumToDiscard.builder().musicKey(musicKey).unmatchedTracks(scannedFiles).build();
	}

	/*
	 * Transforms the matching tracks to TrackToUpdate objects
	 */
	private @NonNull List<TrackToUpdate> transformMatchingToUpdateTracks(MusicKey musicKey,
			List<TrackMetadata> matchingTracks) {
		return matchingTracks.stream()
			.map(tm -> TrackToUpdate.builder()
				.jellyfinId(tm.jellyfinId())
				.disc(tm.disc())
				.number(tm.track())
				.title(tm.metadata().get(JellyfinMetadata.TITLE))
				.album(tm.metadata().get(JellyfinMetadata.ALBUM))
				.albumArtists(musicKey.getAlbumArtists())
				.trackArtists(artistHelper.toArtists(tm.metadata().get(JellyfinMetadata.ARTIST)))
				.year(tm.year())
				.genres(tm.genres())
				.tags(tm.tags())
				.build())
			.toList();
	}

	/*
	 * Return an empty list if matching tracks is equal to scanned tracks in size, else
	 * return the scanned tracks that didn't match
	 */
	private List<ScannedFile> unmatchedTracks(List<TrackMetadata> matchingTracks, List<ScannedFile> scannedFiles) {
		return (matchingTracks.size() == scannedFiles.size()) ? List.of()
				: scannedFiles.stream()
					.filter(sf -> matchingTracks.stream()
						.filter(matched -> !(Objects.equals(matched.track(), sf.track())
								&& Objects.equals(matched.disc(), sf.disc())))
						.findFirst()
						.isEmpty())
					.toList();
	}

	/*
	 * Store in the artistHelper object andy of the album artist that matches between
	 * scanned (MusicKey) and the one in the Jellyfin server for later use, if needed
	 */
	private void storeArtistsInMap(MusicKey musicKey, Item jellyfinAlbum) {
		jellyfinAlbum.artistItems()
			.forEach(artistItem -> musicKey.getAlbumArtists()
				.stream()
				.filter(artist -> Matcher.normalize(artist.getName()).equals(Matcher.normalize(artistItem.getName())))
				.findFirst()
				.ifPresent(artist -> {
					artist.setId(artistItem.getId());
					artistHelper.addArtist(artist);
				}));
	}

	/**
	 * Returns the Jellyfin {@linkplain Item} that matches the required album or artist
	 * from the {@linkplain MusicKey}
	 * @param musicKey Album artist and Album key
	 * @return Optional of Jellyfin {@linkplain Item}
	 * @throws IOException from HTTP client
	 * @throws InterruptedException from HTTP client
	 */
	private Optional<Item> findJellyfinAlbum(MusicKey musicKey) throws IOException, InterruptedException {
		Optional<Item> album = findAlbum(musicKey, null);

		if (album.isPresent()) {
			log.info("Album found: {}", album.get().name());
			album.get()
				.artistItems()
				.forEach( artistHelper::addArtist);
			return album;
		}

		for (Artist albumArtist : musicKey.getAlbumArtists()) {
			Optional<Item> optionalArtist = artistHelper.findArtist(albumArtist.getName());
			if (optionalArtist.isPresent()) {
				Item artist = optionalArtist.get();
				log.info("Artist found: {}", artist.name());
				String artistId = artist.id();
				return findAlbum(musicKey, artistId);
			}
		}

		return Optional.empty();
	}

	/**
	 * Tries to find the album from the {@linkplain MusicKey}. It uses the Album Artist to
	 * avoid wrong matches (same album name)
	 * @param musicKey Key containing Album Artist and Album
	 * @return Optional {@linkplain Item}
	 * @throws IOException from HTTP Client
	 * @throws InterruptedException from HTTP Client
	 */
	private Optional<Item> findAlbum(MusicKey musicKey, String id) throws IOException, InterruptedException {
		log.info("Searching album: artist='{}', album='{}', artistId='{}'", musicKey.getAlbumArtists(),
				musicKey.getAlbum(), id);

		Map<String, String> queryParams = new HashMap<>(ITEMS_ARTIST_ALBUM_QUERYPARAMS);
		if (StringUtils.isNotEmpty(id)) {
			queryParams.put("AlbumArtistIds", id);
		}
		else {
			queryParams.put("searchTerm", Matcher.normalize(musicKey.getAlbum()));
		}

		return jellyfinClient.getItems(queryParams)
			.items()
			.stream()
			.filter(item -> "MusicAlbum".equals(item.type()))
			.filter(item -> sameAlbum(musicKey, item))
			.filter(item -> isVariousArtist(musicKey) || musicKey.getAlbumArtists()
				.stream()
				.anyMatch(albumArtist -> item.artistItems()
					.stream()
					.anyMatch(artist -> sameArtist(albumArtist.getName(), artist.getName()))))
			.findFirst();
	}

	private boolean sameArtist(String artist1, String artist2) {
		log.debug("sameArtist() -> {}, {}", Matcher.normalize(artist1), Matcher.normalize(artist2));
		return Matcher.normalize(artist1).equals(Matcher.normalize(artist2));
	}

	private boolean sameAlbum(MusicKey musicKey, Item item) {
		log.debug("sameAlbum() -> {}, {}", Matcher.normalize(musicKey.getAlbum()), Matcher.normalize(item.name()));
		return Matcher.normalizeToLowercase(musicKey.getAlbum()).equals(Matcher.normalizeToLowercase(item.name()));
	}

	private boolean isVariousArtist(MusicKey musicKey) {
		return musicKey.getAlbumArtists()
			.stream()
			.anyMatch(artist -> "Various Artists".equalsIgnoreCase(artist.getName()));
	}

	/**
	 * Returns the tracks found with a normalized path removing the Jellyfin library
	 * prefix
	 * @param musicItem The album from where to find its tracks
	 * @return List of tracks
	 * @throws IOException from HTTP Client
	 * @throws InterruptedException from HTTP Client
	 */
	private @NonNull List<Item> normalizeJellyfinTracks(Item musicItem) throws IOException, InterruptedException {
		List<Item> tracks = findTracks(musicItem.id());
		log.debug("Tracks found for album '{}': {}", musicItem.name(), tracks);
		return tracks.stream().map(i -> {
			for (String path : libraryPaths) {
				if (i.path().startsWith(path)) {
					return i.withPath(Matcher.normalize(i.path().substring(path.length())));
				}
			}
			return musicItem;
		}).toList();
	}

	/**
	 * Returns the tracks from the parent Id
	 * @param id Parent Id
	 * @return List of {@linkplain Item}
	 * @throws IOException from HTTP Client
	 * @throws InterruptedException from HTTP Client
	 */
	private List<Item> findTracks(String id) throws IOException, InterruptedException {
		Map<String, String> queryParams = new HashMap<>(ITEMS_TRACKS_QUERYPARAMS);
		queryParams.put("ParentId", id);
		List<Item> items = jellyfinClient.getItems(queryParams).items();
		log.debug("Found {} items in search for ParentId '{}'.", items.size(), id);
		return items;
	}

	/**
	 * Matches Jellyfin tracks against library scanned ones
	 * @param normalizedTracks Jellyfin tracks
	 * @param normalizedScanned library scanned
	 * @return List of matches
	 */
	private @NonNull List<TrackMetadata> matchTracks(List<Item> normalizedTracks, List<ScannedFile> normalizedScanned) {
		List<TrackMetadata> matchingTracks = new ArrayList<>();
		StopWatch stopWatch = StopWatch.createStarted();
		normalizedTracks.forEach(track -> {
			for (ScannedFile sf : normalizedScanned) {
				if (track.path().endsWith(sf.path())) {
					log.debug("found '{}' endsWith() '{}", track.path(), sf.path());
					matchingTracks.add(TrackMetadata.from(track, sf));
					break;
				}
			}
		});

		stopWatch.stop();

		log.debug("Scanned tracks size: {}, matching tracks size: {}, Took {}", normalizedScanned.size(),
				matchingTracks.size(), stopWatch);

		// If all files matched, return the result as it is
		if (normalizedScanned.size() == matchingTracks.size()) {
			return matchingTracks;
		}

		// get all those Items that didn't match
		Set<String> matchedIds = matchingTracks.stream().map(TrackMetadata::jellyfinId).collect(Collectors.toSet());

		List<Item> unmatchedTracks = normalizedTracks.stream()
			.filter(track -> !matchedIds.contains(track.id()))
			.toList();

		log.debug("unmatched tracks: {}", unmatchedTracks.size());
		unmatchedTracks.forEach(track -> log.debug("Track: {} - Name: {}", track.indexNumber(), track.name()));

		unmatchedTracks.forEach(item -> {
			for (ScannedFile scannedFile : normalizedScanned) {
				if (matcher.fallbackMatch(item, scannedFile)) {
					matchingTracks.add(TrackMetadata.from(item, scannedFile));
					break;
				}
			}
		});

		return matchingTracks;
	}

}
