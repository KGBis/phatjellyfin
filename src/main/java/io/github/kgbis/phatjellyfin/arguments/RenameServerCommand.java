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
package io.github.kgbis.phatjellyfin.arguments;

import io.github.kgbis.phatjellyfin.action.RenameServerCommandExecutor;
import io.github.kgbis.phatjellyfin.action.importer.model.CliArguments;
import jakarta.inject.Inject;
import lombok.Getter;
import picocli.CommandLine;

import java.util.concurrent.Callable;

@Getter
@CommandLine.Command(name = "rename-server", aliases = "ren", mixinStandardHelpOptions = true,
		header = "Rename a server profile in configuration.", synopsisHeading = "%nUsage: ", description = "")
public class RenameServerCommand implements Callable<Integer> {

	@CommandLine.ArgGroup(multiplicity = "1")
	ServerNameArguments serverName;

	@CommandLine.Spec
	private CommandLine.Model.CommandSpec spec;

	@CommandLine.Option(names = { "-t", "--to" }, required = true, description = "New server profile name.")
	private String targetName;

	@CommandLine.Option(names = { "-a", "--apply" }, description = "Apply changes without asking.")
	private boolean apply = false;

	private final RenameServerCommandExecutor renameServerCommandExecutor;

	@Inject
    public RenameServerCommand(RenameServerCommandExecutor renameServerCommandExecutor) {
        this.renameServerCommandExecutor = renameServerCommandExecutor;
    }

    @Override
	public Integer call() {
		CliArguments arguments = CliArguments.builder()
				.command(spec.commandLine().getCommandName())
				.name(serverName.getName())
				.newName(targetName)
				.apply(apply)
				.build();

		return renameServerCommandExecutor.execute(arguments);
	}

}
