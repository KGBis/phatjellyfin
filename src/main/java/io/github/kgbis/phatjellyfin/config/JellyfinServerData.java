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
package io.github.kgbis.phatjellyfin.config;

import lombok.Builder;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NonNull;

import java.util.regex.Pattern;

import static io.github.kgbis.phatjellyfin.output.MessageManager.API_KEY_NOT_CONFIGURED;
import static io.github.kgbis.phatjellyfin.output.MessageManager.API_KEY_REGEX;
import static io.github.kgbis.phatjellyfin.output.MessageManager.API_KEY_REPLACEMENT;

/**
 * Jellyfin Server Configuration
 *
 * @param url Server URL
 * @param apiKey API key used to "talk" with server
 */
@Builder
public record JellyfinServerData(String url, String apiKey) {

	private static final Pattern API_KEY_PATTERN = Pattern.compile("(?i)^[0-9a-f]{32}$");

	public static boolean isValidApiKey(String apiKey) {
		return apiKey != null && API_KEY_PATTERN.matcher(apiKey).matches();
	}

	@Override
	public @NonNull String toString() {
		return String.format("JellyfinServerData[url=%s, apiKey=%s]", url, getApiKey());
	}

	public String apiKeyStr() {
		return getApiKey();
	}

	private String getApiKey() {
		return StringUtils.isBlank(apiKey()) ? API_KEY_NOT_CONFIGURED
				: apiKey().replaceAll(API_KEY_REGEX, API_KEY_REPLACEMENT);
	}
}
