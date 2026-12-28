package io.github.kgbis.phatjellyfin.action;

import io.github.kgbis.phatjellyfin.action.importer.model.CliArguments;
import io.github.kgbis.phatjellyfin.config.ConfigManager;
import io.github.kgbis.phatjellyfin.output.Console;
import io.github.kgbis.phatjellyfin.output.MessageManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultServerCommandExecutorTest {

	@Mock
	private ConfigManager configManager;

	@Mock
	private Console console;

	@Mock
	private MessageManager messageManager;

	@InjectMocks
	private DefaultServerCommandExecutor defaultServerCommandExecutor;

	@Test
	void testExecuteCommand_ProfileExists() {
		String profile = "testProfile";
		when(configManager.profileExists(profile)).thenReturn(true);

		int status = defaultServerCommandExecutor.executeCommand(CliArguments.builder().name(profile).build());

		assertEquals(0, status);
		verify(configManager).setDefaultProfile(profile);
	}

	@Test
	void testExecuteCommand_ProfileNotFound() {
		String profile = "nonExistentProfile";
		when(configManager.profileExists(profile)).thenReturn(false);

		int status = defaultServerCommandExecutor.executeCommand(CliArguments.builder().name(profile).build());

		assertEquals(1, status);
	}

}
