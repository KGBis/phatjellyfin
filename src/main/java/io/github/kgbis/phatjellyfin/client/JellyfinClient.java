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
package io.github.kgbis.phatjellyfin.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.kgbis.phatjellyfin.action.importer.model.OperationResult;
import io.github.kgbis.phatjellyfin.client.model.Items;
import io.github.kgbis.phatjellyfin.client.model.Library;
import io.github.kgbis.phatjellyfin.client.model.SystemInfo;
import io.github.kgbis.phatjellyfin.client.model.SystemInfoStorage;
import io.github.kgbis.phatjellyfin.client.model.UpdateItem;
import io.github.kgbis.phatjellyfin.config.ConfigManager;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Class to make HTTP calls to Jellyfin
 */
@Singleton
@Slf4j
public class JellyfinClient {

	// @formatter:off
	public static final Map<String, String> ITEMS_ARTIST_ALBUM_QUERYPARAMS = Map.of(
			"IncludeItemTypes", "MusicAlbum,MusicArtist,Artist",
			"fields", "Path,ParentId,Tags,ProviderIds,Genres",
			"recursive", "true"
			// then "searchTerm", "<album>|<artist>"
	);

	public static final Map<String, String> ITEMS_TRACKS_QUERYPARAMS = Map.of(
			"IncludeItemTypes", "Audio",
			"recursive", "true",
			"Fields", "Album,Path,AlbumArtist,AlbumArtists,Artists,IndexNumber,Tags,ProviderIds,Genres"
			// then "ParentId, "<id>"
	);
	// @formatter:on

	private static final String GET_ITEMS_ERROR_MSG = "retrieving Jellyfin items";

	private static final String UPDATE_ITEMS_ERROR_MSG = "updating Jellyfin items";

	private static final String SYSTEM_INFO = "System/Info";

	private static final String SYSTEM_INFO_STORAGE = SYSTEM_INFO + "/Storage";

	private static final String ITEMS = "Items";

	private static final String ITEMS_UPDATE = ITEMS + "/:itemId";

	private static final String BLANK_OR_NULL_VALUE = "Server %s is not set. Blank or null value.";

	private static final String ACCEPT = "Accept";

	private static final String APPLICATION_JSON = "application/json";

	private static final String AUTHORIZATION = "Authorization";

	private static final String AUTHORIZATION_TOKEN = "MediaBrowser Token=\"%s\"";

	private final ConfigManager configManager;

	private final HttpClient httpClient;

	private final ObjectMapper objectMapper = new ObjectMapper();

	private boolean configured = false;

	private Map<String, String> headers;

	private String baseUrl;

	@Inject
	public JellyfinClient(ConfigManager configManager) {
		this.configManager = configManager;
		this.httpClient = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(10)).build();
	}

	public SystemInfo getServerPublicInfo() throws IOException, InterruptedException {
		HttpRequest request = request(SYSTEM_INFO, Map.of(), Map.of()).GET().build();
		return httpClient.send(request, JsonBodyHandler.ofJson(SystemInfo.class)).body();
	}

	public List<Library> getLibraries() throws IOException, InterruptedException {
		HttpRequest request = request(SYSTEM_INFO_STORAGE, Map.of(), Map.of()).GET().build();
		return httpClient.send(request, JsonBodyHandler.ofJson(SystemInfoStorage.class)).body().libraries();
	}

	/**
	 * Get Jellyfin {@linkplain Items} with retry policy
	 * @param queryParams Search arguments
	 * @return Item object. Can be a zero result response
	 * @throws IOException if an I/O error occurs when sending or receiving, or the client
	 * has shut down
	 * @throws InterruptedException If the operation is interrupted
	 */
	public Items getItems(Map<String, String> queryParams) throws IOException, InterruptedException {
		HttpRequest request = request(ITEMS, queryParams, Map.of()).GET().build();
		Items items = Retrier.retry(() -> httpClient.send(request, JsonBodyHandler.ofJson(Items.class)).body(),
				GET_ITEMS_ERROR_MSG);
		log.debug("Search with '{}' returned: {} items", queryParams, items.totalRecordCount());
		return items;
	}

	/**
	 * Update a Jellyfin item with retry policy
	 * @param id Jellyfin item id
	 * @param payload Data to be updated
	 * @return The result of the operation
	 * @throws IOException if an I/O error occurs when sending or receiving, or the client
	 * has shut down
	 * @throws InterruptedException If the operation is interrupted
	 */
	public OperationResult<Void> updateItem(String id, UpdateItem payload) throws IOException, InterruptedException {
		String body = objectMapper.writeValueAsString(payload);

		log.debug("\n{}", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(payload));

		HttpRequest request = request(ITEMS_UPDATE, Map.of(), Map.of(":itemId", id))
			.header("Content-Type", APPLICATION_JSON)
			.POST(HttpRequest.BodyPublishers.ofString(body))
			.build();

		HttpResponse<String> response = Retrier
			.retry(() -> httpClient.send(request, HttpResponse.BodyHandlers.ofString()), UPDATE_ITEMS_ERROR_MSG);

		return getResultFromResponse(response);
	}

	/**
	 * Request builder
	 * @param endpoint Endpoint to be called
	 * @param queryParams map of query parameters
	 * @param pathVars Path variables
	 * @return an {@linkplain HttpRequest.Builder}
	 */
	private HttpRequest.Builder request(String endpoint, Map<String, String> queryParams,
			Map<String, String> pathVars) {
		if (!configured) {
			ensureConfigured();
		}

		String baseUri = StringUtils.joinWith("/", baseUrl, endpoint);

		for (var entry : pathVars.entrySet()) {
			baseUri = Strings.CS.replace(baseUri, entry.getKey(), entry.getValue());
		}

		UriQueryBuilder uriQueryBuilder = new UriQueryBuilder(baseUri);
		queryParams.forEach(uriQueryBuilder::queryParam);

		URI uri = uriQueryBuilder.build();
		HttpRequest.Builder builder = HttpRequest.newBuilder().uri(uri);

		headers.forEach(builder::header);

		return builder;
	}

	private void ensureConfigured() {
		String url;
		String apiKey;

		if (configManager.isLegacyConfig()) {
			url = configManager.getLegacyConfig().getServerData().url();
			apiKey = configManager.getLegacyConfig().getServerData().apiKey();
		}
		else {
			url = configManager.current().getServerData().url();
			apiKey = configManager.current().getServerData().apiKey();
		}

		if (StringUtils.isBlank(url)) {
			throw new IllegalArgumentException(BLANK_OR_NULL_VALUE.formatted("URL"));
		}

		if (StringUtils.isBlank(apiKey)) {
			throw new IllegalArgumentException(BLANK_OR_NULL_VALUE.formatted("API key"));
		}

		if (StringUtils.isBlank(baseUrl)) {
			this.baseUrl = Strings.CI.removeEnd(url, "/");
		}

		if (headers == null) {
			headers = new HashMap<>();
			headers.put(ACCEPT, APPLICATION_JSON);
			headers.put(AUTHORIZATION, AUTHORIZATION_TOKEN.formatted(apiKey));
		}

		configured = true;
	}

	private <T> OperationResult<T> getResultFromResponse(HttpResponse<?> response) {
		if (response.statusCode() >= 200 && response.statusCode() < 300) {
			return new OperationResult<>(true, null, null);
		}

		// in case of error: Build a Result object with the code and message
		log.debug("Update returned status code {}, message {}", response.statusCode(), response.body());
		return new OperationResult<>(false, null, "HTTP %s - %s".formatted(response.statusCode(), response.body()));
	}

}
