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
class RenameServerCommandExecutorTest {

	@Mock
	private ConfigManager configManager;

	@Mock
	private Console console;

	@Mock
	private MessageManager messageManager;

	@InjectMocks
	private RenameServerCommandExecutor underTest;

	@Test
	void testExecuteCommand_ProfileNotFound() {
		String profile = "nonExistentProfile";
		when(configManager.profileExists(profile)).thenReturn(false);

		int status = underTest.executeCommand(CliArguments.builder().name(profile).build());

		assertEquals(1, status);
		verify(configManager, never()).renameProfile(anyString(), anyString());
	}

	@Test
	void testExecuteCommand_ProfileAlreadyExists() {
		String sourceProfile = "dummyProfile";
		String targetProfile = "existingProfile";

		when(configManager.profileExists(sourceProfile)).thenReturn(true);
		when(configManager.profileExists(targetProfile)).thenReturn(true);

		int status = underTest
			.executeCommand(CliArguments.builder().name(sourceProfile).newName(targetProfile).build());

		assertEquals(2, status);
		verify(configManager, never()).renameProfile(anyString(), anyString());
	}

	@ParameterizedTest
	@ValueSource(booleans = { false, true })
	void testExecuteCommand_ManualRenameCancelOrPerformed(boolean confirmRename) {
		String sourceProfile = "dummyProfile";
		String targetProfile = "targetProfile";

		when(configManager.profileExists(sourceProfile)).thenReturn(true);
		when(configManager.profileExists(targetProfile)).thenReturn(false);

		when(console.confirm(anyString())).thenReturn(confirmRename);

		int status = underTest
			.executeCommand(CliArguments.builder().name(sourceProfile).newName(targetProfile).apply(false).build());

		assertEquals(0, status);
		verify(configManager, confirmRename ? times(1) : never()).renameProfile(sourceProfile, targetProfile);
	}

	@Test
	void testExecuteCommand_AutoApplyRenamePerformed() {
		String sourceProfile = "dummyProfile";
		String targetProfile = "targetProfile";

		when(configManager.profileExists(sourceProfile)).thenReturn(true);
		when(configManager.profileExists(targetProfile)).thenReturn(false);

		int status = underTest
			.executeCommand(CliArguments.builder().name(sourceProfile).newName(targetProfile).apply(true).build());

		assertEquals(0, status);
		verify(configManager).renameProfile(sourceProfile, targetProfile);
	}

}