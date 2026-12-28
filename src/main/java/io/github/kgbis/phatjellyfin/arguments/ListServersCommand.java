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

import io.github.kgbis.phatjellyfin.action.ListServersCommandExecutor;
import io.github.kgbis.phatjellyfin.action.importer.model.CliArguments;
import jakarta.inject.Inject;
import picocli.CommandLine;

import java.util.concurrent.Callable;

@CommandLine.Command(name = "info", aliases = "list", /*
														 * mixinStandardHelpOptions =
														 * true,
														 */
		header = "List configuration information.", synopsisHeading = "%nUsage: ", description = "")
public class ListServersCommand implements Callable<Integer> {

	private final ListServersCommandExecutor executor;

	@CommandLine.Spec
	private CommandLine.Model.CommandSpec spec;

	@CommandLine.Option(names = { "-s", "--show-api-key" }, description = "Show clear API key.")
	private boolean showApiKey;

	@Inject
	public ListServersCommand(ListServersCommandExecutor executor) {
		this.executor = executor;
	}

	@Override
	public Integer call() {
		CliArguments arguments = CliArguments.builder()
			.command(spec.commandLine().getCommandName())
			.apply(showApiKey)
			.build();
		return executor.execute(arguments);
	}

}
