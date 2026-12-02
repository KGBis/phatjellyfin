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

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodySubscriber;
import java.net.http.HttpResponse.BodySubscribers;
import java.nio.charset.StandardCharsets;

@Slf4j
public class JsonBodyHandler {

	private static final ObjectMapper objectMapper = new ObjectMapper();

	private JsonBodyHandler() {
		/* This utility class should not be instantiated */
	}

	public static <T> HttpResponse.BodyHandler<T> ofJson(Class<T> targetType) {
		return responseInfo -> {
			logStatus(responseInfo.statusCode());

			return BodySubscribers.mapping(BodySubscribers.ofString(StandardCharsets.UTF_8), body -> {
				try {
					return objectMapper.readValue(body, targetType);
				}
				catch (Exception e) {
					throw new RuntimeException("Error parsing JSON", e);
				}
			});
		};
	}

	@SuppressWarnings("unused")
	public static <T> HttpResponse.BodyHandler<T> ofJson(TypeReference<T> targetType) {
		return responseInfo -> {
			logStatus(responseInfo.statusCode());

			BodySubscriber<InputStream> upstream = BodySubscribers.ofInputStream();
			return BodySubscribers.mapping(upstream, inputStream -> {
				try (inputStream) {
					return objectMapper.readValue(inputStream, targetType);
				}
				catch (Exception e) {
					throw new RuntimeException("Error parsing JSON", e);
				}
			});
		};
	}

	private static void logStatus(int statusCode) {
		log.debug("HTTP/{} {}", statusCode, HttpStatus.getDescription(statusCode));
		if (statusCode < 200 || statusCode >= 300) {
			throw new JellyfinClientException(statusCode);
		}
	}

}
