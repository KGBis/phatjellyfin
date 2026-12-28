package io.github.kgbis.phatjellyfin.action;

import io.github.kgbis.phatjellyfin.Application;
import io.github.kgbis.phatjellyfin.action.importer.model.CliArguments;
import io.github.kgbis.phatjellyfin.config.ConfigManager;
import io.github.kgbis.phatjellyfin.config.JellyfinServerData;
import io.github.kgbis.phatjellyfin.output.Console;
import io.github.kgbis.phatjellyfin.output.MessageManager;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AddServerCommandExecutorTest {

	@Mock
	private ConfigManager configManager;

	@Mock
	private Console console;

	@Mock
	private MessageManager messageManager;

	@InjectMocks
	private AddServerCommandExecutor underTest;

	@Test
	void testExecuteCommand_ExecutionSuccess() {
		String profile = "dummyProfie";
		String url = "http://localhost";
		String apiKey = StringUtils.leftPad("1", 32, "0");

		JellyfinServerData serverData = JellyfinServerData.builder().url(url).apiKey(apiKey).build();

		when(configManager.profileExists(profile)).thenReturn(false);
		when(configManager.getProfile(profile)).thenReturn(serverData);

		int status = underTest.executeCommand(CliArguments.builder().name(profile).url(url).apiKey(apiKey).build());

		assertEquals(0, status);
		verify(configManager).addProfile(profile, serverData);
	}

	@Test
	void testExecuteCommand_MissingApiKeyExecutionSuccess() {
		String profile = "dummyProfie";
		String url = "http://localhost";

		JellyfinServerData serverData = JellyfinServerData.builder().url(url).build();

		when(configManager.profileExists(profile)).thenReturn(false);
		when(configManager.getProfile(profile)).thenReturn(serverData);

		int status = underTest.executeCommand(CliArguments.builder().name(profile).url(url).build());

		assertEquals(0, status);
		verify(configManager).addProfile(profile, serverData);
	}

	@Test
	void testExecuteCommand_MissingUrlThrowsException() {
		String profile = "dummyProfie";

		JellyfinServerData serverData = JellyfinServerData.builder().build();

		assertThrows(Application.ApplicationException.class,
				() -> underTest.executeCommand(CliArguments.builder().name(profile).build()));

		verify(configManager, never()).addProfile(profile, serverData);
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"localhost:8096", // No protocol
			"123.45.10.100", // non absolute
			"ftp://localhost:8096" // no http or https
	})
	void testExecuteCommand_BadUrlThrowsException(String badUrl) {
		String profile = "dummyProfie";
		JellyfinServerData serverData = JellyfinServerData.builder().url(badUrl).build();

		assertThrows(Application.ApplicationException.class,
				() -> underTest.executeCommand(CliArguments.builder().name(profile).url(badUrl).build()));

		verify(configManager, never()).addProfile(profile, serverData);
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"nonHexaApiKey", // Non hexadecimal
			"12345", // short key
			"224c5e3117dd4512b4c43e634a5eeaf21e28353" // long key
	})
	void testExecuteCommand_BadApiKeyThrowsException(String key) {
		String profile = "dummyProfie";
		String url = "http://localhost:8096";

		JellyfinServerData serverData = JellyfinServerData.builder().url(url).build();

		assertThrows(Application.ApplicationException.class,
				() -> underTest.executeCommand(CliArguments.builder().name(profile).url(url).apiKey(key).build()));

		verify(configManager, never()).addProfile(profile, serverData);
	}

	@ParameterizedTest
	@CsvSource({ "false, 2", "true, 0" })
	void testExecuteCommand_ProfileAlreadyExists(boolean replace, int expected) {
		String profile = "dummyProfie";
		String url = "http://localhost";
		String apiKey = StringUtils.leftPad("1", 32, "0");

		JellyfinServerData serverData = JellyfinServerData.builder().url(url).apiKey(apiKey).build();

		when(configManager.profileExists(profile)).thenReturn(true);

		if (replace) {
			when(configManager.getProfile(profile)).thenReturn(serverData);
		}

		int status = underTest
				.executeCommand(CliArguments.builder().name(profile).url(url).apiKey(apiKey).replace(replace).build());

		assertEquals(expected, status);
		verify(configManager, replace ? times(1) : never()).addProfile(profile, serverData);
	}

}