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
package io.github.kgbis.phatjellyfin.output;

import io.github.kgbis.phatjellyfin.Application;
import io.github.kgbis.phatjellyfin.config.ConfigManager;
import io.github.kgbis.phatjellyfin.config.FullConfig;
import io.github.kgbis.phatjellyfin.config.JellyfinServerData;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.apache.commons.lang3.StringUtils;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import static io.github.kgbis.phatjellyfin.Application.UNKNOWN_VERSION;

@Singleton
public class MessageManager {

	public static final String API_KEY_INVALID = "Bad API Key. Length or content is invalid.";

	public static final String API_KEY_NOT_CONFIGURED = "not configured";

	public static final String API_KEY_REGEX = "^(.{4}).*(.{4})$";

	public static final String API_KEY_REPLACEMENT = "$1************************$2";

	public static final String APPLY_CHANGES = "Apply changes to Jellyfin? [Y/n]: ";

	public static final String COMMAND_CANCELLED = """
			🛑 %s cancelled.

			PhatJellyfin will now exit.
			""";

	public static final String COMMAND_FINISHED = "✅ Command execution finished.";

	public static final String COMMAND_RUNNING = "🚀 Running command: %s";

	public static final String ERROR_INVALIDFORMAT_CONFIG = "Invalid configuration file: %s\nSection: '%s', Invalid key: '%s'\nValid value(s): %s";

	public static final String ERROR_READ_CONFIG = "Unable to read configuration file: %s";

	public static final String ERROR_SERVER_UNREACHABLE = "Unable to reach Jellyfin server: %s";

	public static final String ERROR_UNKNOWNPROPERTY_CONFIG = "Invalid configuration file: %s\nInvalid key: '%s', Valid value(s): %s";

	public static final String FAILED_ITEM = "%s, reason: %s";

	public static final String INCORRECT_ANSWER = "Please answer 'y' or 'n'.";

	public static final String INCORRECT_ANSWER_SPACES = "Answer cannot contain spaces.";

	public static final String LIST_MESSAGE = """

			⚙️ Default profile: %s
			📜 Configured servers:
			%s
			🏷️ Metadata mapping:
			    %s
			""";

	public static final String MATCHING_TRACKS = "⚙️ Matching Jellyfin tracks for %s";

	public static final String MIGRATE_LEGACY_CONFIG = "Enter a name for this server profile [%s]: ";

	public static final String MIGRATION_COMPLETED = """
			👉 Configuration file successfully converted to the new format.
			   Please review the configuration file before continuing.
			   New configuration file: %s
			   Backup file: %s

			PhatJellyfin will now exit.
			""";

	public static final String MIGRATION_ERROR = """
			👉 Configuration file couldn't be converted to the new format.
			   Please review the logs for error cause.
			   Log file: %s

			PhatJellyfin will now exit.
			""";

	public static final String MIGRATION_SKIPPED = """
			🛑 Configuration not converted to new format.
			   New format configuration file is needed in order to run the program.

			PhatJellyfin will now exit.
			""";

	public static final String NO_UPDATES = "❗ No files to update, PhatJellyfin will now exit.";

	public static final String PROCESS_FINISHED = "\uD83C\uDFC1 Process finished in %s";

	public static final String PROFILE_ALREADY_EXISTS = """
			❗Profile '%s' already exists. Operation cannot be done.

			PhatJellyfin will now exit.
			""";

	public static final String PROFILE_NAME_NOTFOUND = """
			❗Profile '%s' not found.

			👉 Available server profiles are: %s

			PhatJellyfin will now exit.
			""";

	public static final String PROFILE_NOTFOUND_MESSAGE = """
			❗ %s

			👉 Available server profiles are: %s
			   Default server profile is: %s
			   Use one of the profiles above, or omit '--server' to use the default.

			PhatJellyfin will now exit.
			""";

	public static final String PROFILE_REMOVE = "Do you want to remove '%s' profile? [Y/n]: ";

	public static final String PROFILE_RENAME = "Do you want to rename '%s' profile to '%s'? [Y/n]: ";

	public static final String SCANNING_FOLDER = "⚙️ Scanning music folder '%s'";

	public static final String SCAN_ERROR_SUMMARY = """
			❌ Folder scan finished for '%s' with error: %s

			PhatJellyfin will now exit.
			""";

	public static final String SERVER_PROFILE = """
			    🖥️ Server profile: %s
			       Server URL: %s
			       API Key: %s
			""";

	public static final String UPDATE_SUMMARY = """
			✅ Jellyfin metadata update finished.

			    📊 Update summary:
			       Updated %s item%s
			       Failed %s item%s
			     %s
			""";

	public static final String UPDATING_TRACKS = "♻️ Updating Jellyfin metadata...";

	public static final String URL_NON_ABSOLUTE = """
			Invalid server URL.
			Please provide an absolute URL, including protocol and port.
			""";

	public static final String URL_NON_HTTP = "Supported protocols are 'http://' or 'https://'";

	public static final String URL_UNKNOWN_PROTOCOL = """
			Unknown protocol.
			Use 'http://' or 'https://' before server name. i.e. http://my-server:8086
			""";
	static final String LEGACY_CONFIG_MESSAGE = """
			❗ %s

			Do you want to convert it to the new format? [Y/n]:\s
			""";

	// Application Logo
	static final String LOGO = """
			   ___ _           _    __       _ _        __ _      \s
			  / _ \\ |__   __ _| |_  \\ \\  ___| | |_   _ / _(_)_ __ \s
			 / /_)/ '_ \\ / _` | __|  \\ \\/ _ \\ | | | | | |_| | '_ \\\s
			/ ___/| | | | (_| | |_/\\_/ /  __/ | | |_| |  _| | | | |
			\\/    |_| |_|\\__,_|\\__\\___/ \\___|_|_|\\__, |_| |_|_| |_|
			Because your Jellyfin deserves proper|___/ metadata too\s
			%s
			""";

	// Metadata configuration line template
	static final String METADATA_MAPPING_TEMPLATE = "Using \"%s\" for Jellyfin '%s'";

	// Server info
	static final String SERVER_INFO_MESSAGE = """
			✅ Jellyfin server found:
			       Name: %s
			       Version: %s
			       Address: %s
			""";

	private static final String CONFIG_ERROR_MESSAGE = """
			❗ %s

			%s
			👉 Please review and edit the configuration file before running PhatJellyfin again.
			   Configuration file: %s

			PhatJellyfin will now exit.
			""";

	// Configuration summary template. Uses LegacyConfig and METADATA_MAPPING_TEMPLATE
	private static final String CONFIG_MESSAGE = """
			📜 Runtime configuration:

			    🖥️ Jellyfin configuration:
			       Server profile: %s
			       Server URL: %s
			       API Key: %s

			    🏷️ Metadata mapping:
			       %s
			""";

	private static final String COMMAND_ADD_SERVER_WARNING = """
			❗ Server profile '%s' already exists.
			   Use --replace to overwrite its configuration.

			PhatJellyfin will now exit.
			""";

	private static final String COMMAND_ADD_SERVER_SUMMARY = """
			  📡 Server profile %s:
			     Name:    %s
			     URL:     %s
			     API key: %s

			PhatJellyfin will now exit.
			""";

	private static final String SCAN_SUCCESS_SUMMARY = """
			✅ Folder scan finished.

			    📊 Scan summary:
			       To update: %s file%s
			       Skipped: %s file%s %s
			       Failed to read: %s file%s
			""";

	private static final String MATCHING_SUMMARY = """
			✅ Library matching finished.

			    📊 Matching summary:
			       Matched %s track%s
			       Matched %s album%s
			       Unmatched %s track%s
			       Unmatched %s album%s
			""";

	private static final String SCAN_FOLDERS = """
			📁 Folders to scan:
			%s
			🔍 Starting %smusic scan%s...
			""";

	private final ConfigManager configManager;

	@Inject
	public MessageManager(ConfigManager configManager) {
		this.configManager = configManager;
	}

	public String logo() {
		String appversion = Application.getVersion();
		String line;
		if (appversion.equals(UNKNOWN_VERSION)) {
			line = "";
		}
		else {
			appversion = "v" + appversion;
			line = spaces(55 - appversion.length()) + appversion;
		}

		return LOGO.formatted(line);
	}

	public String infoMessage(boolean showApiKey) {
		FullConfig config = configManager.current();

		String metadata = metadataMessage(4).stripTrailing();

		String profiles = configManager.getProfiles().stream().map(s -> {
			JellyfinServerData profile = configManager.getProfile(s);
			return MessageManager.SERVER_PROFILE.formatted(s, profile.url(),
					showApiKey ? profile.apiKey() : profile.apiKeyStr());
		}).collect(Collectors.joining(System.lineSeparator()));

		return MessageManager.LIST_MESSAGE.formatted(config.getDefaultServer(), profiles.stripTrailing(), metadata);
	}

	public String configMsg() {
		FullConfig config = configManager.current();

		String metadata = metadataMessage(7);

		String apiKey = StringUtils.isBlank(config.getServerData().apiKey()) ? API_KEY_NOT_CONFIGURED
				: config.getServerData().apiKey().replaceAll(API_KEY_REGEX, API_KEY_REPLACEMENT);

		return CONFIG_MESSAGE.formatted(config.getServerProfile(), config.getServerData().url(), apiKey, metadata);
	}

	public String metadataMessage(int spaces) {
		// Build metadata section
		StringBuilder stringBuilder = new StringBuilder();
		configManager.current()
			.getMetadata()
			.entrySet()
			.stream()
			.map(entry -> METADATA_MAPPING_TEMPLATE.formatted(
					StringUtils.isBlank(entry.getValue()) ? "" : entry.getValue(), entry.getKey().getDisplayName()))
			.sorted()
			.forEach(s -> stringBuilder.append(s).append("\n").append(spaces(spaces)));
		return stringBuilder.toString();
	}

	public String configError(String error, String configFilePath) {
		return CONFIG_ERROR_MESSAGE.formatted(error, configMsg(), configFilePath);
	}

	public String legacyConfig(String msg) {
		return LEGACY_CONFIG_MESSAGE.formatted(msg);
	}

	public String serverInfoMsg(String name, String version, String address) {
		return SERVER_INFO_MESSAGE.formatted(name, version, address);
	}

	public String startScanMsg(Collection<Path> rootFolders, boolean recursive, boolean update) {
		StringBuilder s = new StringBuilder();
		for (Path rootFolder : rootFolders) {
			s.append(spaces(4)).append("\uD83D\uDCC2 ").append(rootFolder.toString()).append("\n");
		}
		String folders = s.toString();
		return SCAN_FOLDERS.formatted(folders, recursive ? "recursive " : "", update ? " for update" : "");
	}

	public String scanSuccessMsg(int scanned, int skipped, int error, boolean isUpdate) {
		return SCAN_SUCCESS_SUMMARY.formatted(scanned, sOrBlank(scanned), skipped, sOrBlank(skipped),
				isUpdate ? "" : "(no custom tags)", error, sOrBlank(error));
	}

	public String matchingResultMsg(int tracksMatching, int albumsMatching, int tracksNotMatching,
			int albumsNotMatching) {
		return MATCHING_SUMMARY.formatted(tracksMatching, sOrBlank(tracksMatching), albumsMatching,
				sOrBlank(albumsMatching), tracksNotMatching, sOrBlank(tracksNotMatching), albumsNotMatching,
				sOrBlank(albumsNotMatching));
	}

	public String updateResultMsg(int success, int failures, String failedUpdates) {
		return UPDATE_SUMMARY.formatted(success, sOrBlank(success), failures, sOrBlank(failures), failedUpdates);
	}

	public String failedUpdatesMsg(List<String> failureItems) {
		if (failureItems.isEmpty()) {
			return "";
		}

		StringBuilder s = new StringBuilder();
		s.append("\n").append(spaces(4)).append("Failed updates:");
		for (String failureItem : failureItems) {
			s.append("\n").append(spaces(6)).append(failureItem);
		}

		return s.toString();
	}

	public String getCommandAddServerSummary() {
		return StringUtils.join(COMMAND_FINISHED, System.lineSeparator(), System.lineSeparator(),
				COMMAND_ADD_SERVER_SUMMARY);
	}

	public String getCommandAddServerWarning() {
		return StringUtils.join(System.lineSeparator(), COMMAND_ADD_SERVER_WARNING);
	}

	private String sOrBlank(int value) {
		return value == 1 ? "" : "s";
	}

	private String spaces(int count) {
		return " ".repeat(count);
	}

}
