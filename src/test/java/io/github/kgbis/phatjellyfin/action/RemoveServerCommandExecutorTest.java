package io.github.kgbis.phatjellyfin.action;

import io.github.kgbis.phatjellyfin.action.importer.model.CliArguments;
import io.github.kgbis.phatjellyfin.config.ConfigManager;
import io.github.kgbis.phatjellyfin.output.Console;
import io.github.kgbis.phatjellyfin.output.MessageManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RemoveServerCommandExecutorTest {

	@Mock
	private ConfigManager configManager;

	@Mock
	private Console console;

	@Mock
	private MessageManager messageManager;

	@InjectMocks
	private RemoveServerCommandExecutor underTest;

	@Test
	void testExecuteCommand_ProfileNotFound() {
		String profile = "nonExistentProfile";
		when(configManager.profileExists(profile)).thenReturn(false);

		int status = underTest.executeCommand(CliArguments.builder().name(profile).build());

		assertEquals(1, status);
		verify(configManager, never()).removeProfile(profile);
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	void testExecuteCommand_ManualApplyCancelledOrPerformed(boolean confirm) {
		String profile = "dummyProfile";

		when(configManager.profileExists(profile)).thenReturn(true);
		when(console.confirm(anyString())).thenReturn(confirm);

		int status = underTest.executeCommand(CliArguments.builder().name(profile).apply(false).build());

		assertEquals(0, status);
		verify(configManager, confirm ? times(1) : never()).removeProfile(profile);
	}

	@Test
	void testExecuteCommand_AutoApplyRemovePerformed() {
		String profile = "dummyProfile";

		when(configManager.profileExists(profile)).thenReturn(true);

		int status = underTest.executeCommand(CliArguments.builder().name(profile).apply(true).build());

		assertEquals(0, status);
		verify(configManager).removeProfile(profile);
	}

}