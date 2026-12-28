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

import io.github.kgbis.phatjellyfin.action.AddServerCommandExecutor;
import io.github.kgbis.phatjellyfin.action.CommandExecutor;
import io.github.kgbis.phatjellyfin.action.importer.model.CliArguments;
import jakarta.inject.Inject;
import lombok.Getter;
import picocli.CommandLine;

import java.util.concurrent.Callable;

@Getter
@CommandLine.Command(name = "add-server", aliases = "add", mixinStandardHelpOptions = true,
		header = "Add a new server profile to configuration.", synopsisHeading = "%nUsage: ", description = "")
public class AddServerCommand implements Callable<Integer> {

	private final CommandExecutor addServerCommandExecutor;

	@CommandLine.Spec
	private CommandLine.Model.CommandSpec spec;

	@CommandLine.ArgGroup(multiplicity = "1")
	ServerNameArguments serverName;

	@CommandLine.Option(names = { "-u", "--url" }, required = true, description = "Server URL, including port.")
	private String url;

	@CommandLine.Option(names = { "-k", "--api-key" }, required = true, description = "Server API key.")
	private String apiKey;

	@CommandLine.Option(names = { "-r", "--replace" },
			description = "Replace server data if already exists (overwrite).")
	private boolean replace = false;

	@Inject
	public AddServerCommand(AddServerCommandExecutor addServerActionExecutor) {
		this.addServerCommandExecutor = addServerActionExecutor;
	}

	@Override
	public Integer call() {
		CliArguments arguments = CliArguments.builder()
			.command(spec.commandLine().getCommandName())
			.name(serverName.getName())
			.url(url)
			.apiKey(apiKey)
			.replace(replace)
			.build();
		return addServerCommandExecutor.execute(arguments);
	}

}
