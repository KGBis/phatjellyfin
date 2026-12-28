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

import com.google.inject.Guice;
import com.google.inject.Injector;
import io.github.kgbis.phatjellyfin.arguments.PhatJellyfinHelpFactory;
import io.github.kgbis.phatjellyfin.arguments.PicocliGuiceFactory;
import io.github.kgbis.phatjellyfin.arguments.RootCommand;
import io.github.kgbis.phatjellyfin.ioc.PhatJellyfinModule;
import io.github.kgbis.phatjellyfin.log.LogbackConfiguration;
import io.github.kgbis.phatjellyfin.output.Console;
import io.github.kgbis.phatjellyfin.output.MessageManager;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.apache.commons.lang3.time.StopWatch;
import picocli.CommandLine;

@Singleton
public class PhatJellyfin {

	private final Console console;

	private final Injector injector;

	private final LogbackConfiguration logbackConfiguration;

	private final /* Provider<RootCommand> */RootCommand mainCommandProvider;

	private final MessageManager messageManager;

	private final PhatJellyfinHelpFactory phatJellyfinHelpFactory;

	@Inject
	public PhatJellyfin(Injector injector, Console console, MessageManager messageManager,
			LogbackConfiguration logbackConfiguration, /* Provider<RootCommand> */RootCommand mainCommandProvider,
			PhatJellyfinHelpFactory phatJellyfinHelpFactory) {
		this.injector = injector;
		this.console = console;
		this.messageManager = messageManager;
		this.logbackConfiguration = logbackConfiguration;
		this.mainCommandProvider = mainCommandProvider;
		this.phatJellyfinHelpFactory = phatJellyfinHelpFactory;
	}

	public int execute(String[] args) {
		// start stopwatch
		StopWatch stopWatch = StopWatch.createStarted();

		// Create command line
		CommandLine cmd = new CommandLine(mainCommandProvider/* .get() */, new PicocliGuiceFactory(injector))
			.setOut(console.getOut())
			.setErr(console.getOut())
			.setOptionsCaseInsensitive(true)
			.setExecutionStrategy(parseResult -> {
				// Set log level fot main action and other commands
				RootCommand rootCmd = (RootCommand) parseResult.commandSpec().root().userObject();
				logbackConfiguration.configure(rootCmd.getLogLevel(), false);
				return new CommandLine.RunLast().execute(parseResult);
			});

		// Banner, "Commands:" section and exception handlers
		configureHelpAndErrors(cmd);

		// If no arguments are passed, display the help automatically.
		if (args.length == 0) {
			cmd.usage(console.getOut());
			return 0;
		}

		// execute() parses, validates, handles -h/--help, prints syntax errors, and calls
		// the call() method of the corresponding command or subcommand
		try {
			return cmd.execute(args);
		}
		finally {
			if (showEndOfProcess(cmd)) {
				console.printEndOfProcess(stopWatch);
			}
		}
	}

	private boolean showEndOfProcess(CommandLine cmd) {
		CommandLine.ParseResult parseResult = cmd.getParseResult();

		while (parseResult != null) {
			if (parseResult.isUsageHelpRequested() || parseResult.isVersionHelpRequested()
					|| parseResult.commandSpec().userObject() instanceof CommandLine.HelpCommand) {
				return false;
			}
			parseResult = parseResult.subcommand();
		}

		return true;
	}

	private void configureHelpAndErrors(CommandLine cmd) {
		// general help options
		cmd.setUsageHelpWidth(120).setUsageHelpAutoWidth(true).setUsageHelpLongOptionsMaxWidth(30);

		// Custom help
		cmd.setHelpFactory(phatJellyfinHelpFactory::createHelp);

		// Banner for all commands "--version"
		cmd.getCommandSpec().version(messageManager.logo());
		cmd.getSubcommands().values().forEach(sub -> sub.getCommandSpec().version(messageManager.logo()));

		// Parameter Exception handler
		cmd.setParameterExceptionHandler(phatJellyfinHelpFactory);

		// Execution Exception handler
		cmd.setExecutionExceptionHandler(phatJellyfinHelpFactory);
	}

	static void main(String[] args) {
		// System property for Guice
		System.setProperty("guice_bytecode_gen_option", "DISABLED");

		Injector injector = Guice.createInjector(new PhatJellyfinModule());
		PhatJellyfin phatJellyfin = injector.getInstance(PhatJellyfin.class);

		// execute
		int exitCode = phatJellyfin.execute(args);
		System.exit(exitCode);
	}

}
