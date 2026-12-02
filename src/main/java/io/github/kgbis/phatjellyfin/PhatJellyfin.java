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
package io.github.kgbis.phatjellyfin;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.google.inject.Guice;
import com.google.inject.Injector;
import io.github.kgbis.phatjellyfin.arguments.CliArguments;
import io.github.kgbis.phatjellyfin.arguments.CliParser;
import io.github.kgbis.phatjellyfin.client.JellyfinClient;
import io.github.kgbis.phatjellyfin.client.model.Library;
import io.github.kgbis.phatjellyfin.client.model.SystemInfo;
import io.github.kgbis.phatjellyfin.config.ConfigException;
import io.github.kgbis.phatjellyfin.config.ConfigManager;
import io.github.kgbis.phatjellyfin.importer.Importer;
import io.github.kgbis.phatjellyfin.importer.model.JellyfinMetadata;
import io.github.kgbis.phatjellyfin.importer.model.OperationResult;
import io.github.kgbis.phatjellyfin.ioc.PhatJellyfinModule;
import io.github.kgbis.phatjellyfin.log.LogbackConfiguration;
import io.github.kgbis.phatjellyfin.output.Console;
import io.github.kgbis.phatjellyfin.output.MessageManager;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.time.StopWatch;
import org.jspecify.annotations.NonNull;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static io.github.kgbis.phatjellyfin.output.MessageManager.ERROR_INVALIDFORMAT_CONFIG;
import static io.github.kgbis.phatjellyfin.output.MessageManager.ERROR_READ_CONFIG;
import static io.github.kgbis.phatjellyfin.output.MessageManager.ERROR_SERVER_UNREACHABLE;
import static io.github.kgbis.phatjellyfin.output.MessageManager.ERROR_UNKNOWNPROPERTY_CONFIG;

@Singleton
@Slf4j
public class PhatJellyfin {

	private final CliParser cliParser;

	private final ConfigManager configManager;

	private final Console console;

	private final Importer importer;

	private final JellyfinClient jellyfinClient;

	private final LogbackConfiguration logbackConfiguration;

	private final MessageManager messageManager;

	private StopWatch stopWatch;

	@Inject
	public PhatJellyfin(Console console, MessageManager messageManager, CliParser cliParser,
			ConfigManager configManager, LogbackConfiguration logbackConfiguration, Importer importer,
			JellyfinClient jellyfinClient) {
		this.console = console;
		this.messageManager = messageManager;
		this.cliParser = cliParser;
		this.configManager = configManager;
		this.logbackConfiguration = logbackConfiguration;
		this.importer = importer;
		this.jellyfinClient = jellyfinClient;
	}

	private void initialize(String[] args) {
		// start stopwatch
		stopWatch = StopWatch.createStarted();

		// parse command line arguments
		CliArguments cliArguments = cliParser.parseCommandLine(args, jc -> {
			jc.usage();
			System.exit(0);
		});

		// Configure log output
		logbackConfiguration.configure(cliArguments.getLogLevel(), false);

		// Store parsed arguments
		configManager.storeArguments(cliArguments);
	}

	@SuppressWarnings("java:S2142")
	private void start() {
		// print logo on console
		console.println(messageManager.logo());

		try {
			checkCompleteConfiguration();
			checkRootFolders();
			showConfig();
			checkJellyfinServer();
			importer.run();
		}
		catch (IllegalArgumentException e) {
			log.error(e.getMessage());
			abort(e.getMessage());
		}
		catch (IOException | InterruptedException e) {
			log.error(e.getMessage());
			String msg = getErrorMsg(e, configManager.getConfigFile().toString());
			abort(msg);
		}
		catch (ConfigException e) {
			log.warn(e.getMessage());
			showConfigAndExit(e);
		}

		console.println(stopWatch);
	}

	private @NonNull String getErrorMsg(Exception e, String file) {
		return switch (e) {
			case InvalidFormatException ife -> {
				Object value = ife.getValue();
				List<JsonMappingException.Reference> path = ife.getPath();
				String fieldName = path.isEmpty() ? "" : path.getLast().getFieldName();
				Class<?> targetType = ife.getTargetType();
				String target = "";
				if (targetType.isAssignableFrom(JellyfinMetadata.class)) {
					target = Arrays.stream(JellyfinMetadata.values()).map(Enum::name).collect(Collectors.joining(", "));
				}
				yield ERROR_INVALIDFORMAT_CONFIG.formatted(file, fieldName, value, target);
			}
			case UnrecognizedPropertyException upe -> {
				String propertyName = upe.getPropertyName();
				String known = upe.getKnownPropertyIds()
					.stream()
					.map(Object::toString)
					.collect(Collectors.joining(", "));
				yield ERROR_UNKNOWNPROPERTY_CONFIG.formatted(file, propertyName, known);
			}
			default -> ERROR_READ_CONFIG.formatted(file);
		};
	}

	/**
	 * Utility method to show error message to console and exit
	 * @param message Message to show
	 */
	private void abort(String message) {
		console.printErrorAndStopWatch(message, stopWatch);
		System.exit(-1);
	}

	private void checkCompleteConfiguration() throws IOException {
		configManager.checkCompleteConfiguration();
	}

	@SuppressWarnings("java:S2142")
	private void checkJellyfinServer() {
		try {
			SystemInfo info = jellyfinClient.getServerPublicInfo();
			console.println(messageManager.serverInfoMsg(info.serverName(), info.version(), info.localAddress()));

			List<Library> libraries = jellyfinClient.getLibraries();
			configManager.addServerLibraries(libraries);
		}
		catch (IOException | InterruptedException e) {
			abort(ERROR_SERVER_UNREACHABLE.formatted(e.getMessage()));
		}

	}

	/**
	 * Checks if folder path exists and we can read from it
	 */
	private void checkRootFolders() throws IOException {
		OperationResult<Void> result = importer.rootFoldersExistAndReadable(configManager.current().getRootFolders());
		if (!result.isSuccess()) {
			abort(result.getErrorCause());
		}
	}

	private void showConfig() {
		console.print(messageManager.configMsg());
	}

	private void showConfigAndExit(ConfigException e) {
		String file = configManager.getConfigFile().toString();
		String msg = messageManager.configError(e.getMessage(), file);
		console.printAndStopWatch(msg, stopWatch);
		System.exit(0);
	}

	static void main(String[] args) {
		// System property for Guice
		System.setProperty("guice_bytecode_gen_option", "DISABLED");

		Injector injector = Guice.createInjector(new PhatJellyfinModule());
		PhatJellyfin phatJellyfin = injector.getInstance(PhatJellyfin.class);

		phatJellyfin.initialize(args);
		phatJellyfin.start();
	}

}
