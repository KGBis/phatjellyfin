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

import io.github.kgbis.phatjellyfin.output.Console;
import io.github.kgbis.phatjellyfin.output.MessageManager;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import picocli.CommandLine;

import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static picocli.CommandLine.Help;
import static picocli.CommandLine.Help.ColorScheme;
import static picocli.CommandLine.IExecutionExceptionHandler;
import static picocli.CommandLine.IParameterExceptionHandler;
import static picocli.CommandLine.Model.CommandSpec;
import static picocli.CommandLine.Model.UsageMessageSpec;
import static picocli.CommandLine.ParameterException;
import static picocli.CommandLine.ParseResult;

@Slf4j
@Singleton
public class PhatJellyfinHelpFactory implements IParameterExceptionHandler, IExecutionExceptionHandler {

	private static final List<String> excludedKeys = List.of(UsageMessageSpec.SECTION_KEY_HEADER,
			UsageMessageSpec.SECTION_KEY_HEADER_HEADING);

	private static final String OPTIONS_STR = "Options:";

	private final Console console;

	private final MessageManager messageManager;

	@Inject
	public PhatJellyfinHelpFactory(Console console, MessageManager messageManager) {
		this.console = console;
		this.messageManager = messageManager;
	}

	static String alignParameterBlock(String block) {
		// Calculate initial spaces before the parameter text (with or without `[]`)
		Matcher m = Pattern.compile("^( *)(\\[[^]]+]|\\S+)( *)").matcher(block);
		if (!m.find()) {
			return block;
		}

		int leadingSpaces = m.group(1).length(); // 6 before [<folders>...]
		String paramLabel = m.group(2); // "[<folders>...]"
		int middleSpaces = m.group(3).length(); // 13 until "Source folders [..]"

		// leave 2 spaces at the beginning (like options) and add the remainder to the
		// middle section to compensate.
		int targetLeading = 2;
		int removedSpaces = Math.max(0, leadingSpaces - targetLeading); // 6 - 2 = 4
		int newMiddleSpaces = middleSpaces + removedSpaces; // 13 + 4 = 17

		// Split text in lines
		String[] lines = block.split("\\R", -1);

		// First line: 2 spaces + paramLabel + (13 + 4) in-between spaces + description
		String firstLineDesc = lines[0].substring(m.end());
		lines[0] = " ".repeat(targetLeading) + paramLabel + " ".repeat(newMiddleSpaces) + firstLineDesc;

		// Next lines (if any): Already indented with previous description
		// They start at column 33
		return String.join(System.lineSeparator(), lines);
	}

	/**
	 * Returns a fresh new custom Help
	 * @param commandSpec Command specification
	 * @param colorScheme Color scheme
	 * @return a CommandLine.Help
	 */
	public Help createHelp(CommandSpec commandSpec, ColorScheme colorScheme) {
		return new Help(commandSpec, colorScheme) {

			@Override
			public String parameterList(List<CommandLine.Model.PositionalParamSpec> positionalParams, Layout layout,
					IParamLabelRenderer paramLabelRenderer) {
				String s = super.parameterList(positionalParams, layout, paramLabelRenderer);
				return alignParameterBlock(s);
			}

			@Override
			public String header(Object... params) {
				return StringUtils.joinWith(System.lineSeparator(), messageManager.logo(), super.header(params));
			}

			@Override
			public String parameterListHeading(Object... params) {
				return super.parameterList().isEmpty() ? "" : StringUtils.joinWith(System.lineSeparator(),
						"Parameters:", super.parameterListHeading(params));
			}

			@Override
			public String optionListHeading(Object... params) {
				int matches = StringUtils.countMatches(super.parameterList(), System.lineSeparator());
				String options = matches == 1 ? System.lineSeparator() + OPTIONS_STR : OPTIONS_STR;
				return super.optionList().isEmpty() ? ""
						: StringUtils.joinWith(System.lineSeparator(), options, super.optionListHeading(params));
			}

			@Override
			public String commandListHeading(Object... params) {
				return super.commandList().isEmpty() ? ""
						: StringUtils.join(System.lineSeparator(), super.commandListHeading(params));
			}
		};
	}

	@Override
	public int handleParseException(ParameterException ex, String[] args) {
		CommandLine failedCmd = ex.getCommandLine();
		Help help = failedCmd.getHelp();

		// 1. ASCII banner
		console.println(messageManager.logo());

		// 2. Error in red
		console.printlnError(ex.getMessage());

		// 3. Render sections without header
		StringBuilder sb = new StringBuilder();

		failedCmd.getHelpSectionKeys()
			.stream()
			.filter(key -> !excludedKeys.contains(key))
			.map(key -> failedCmd.getHelpSectionMap().get(key))
			.filter(Objects::nonNull)
			.forEach(iHelpSectionRenderer -> sb.append(iHelpSectionRenderer.render(help)));

		// stripLeading() removes any leading space or line break
		console.print(sb.toString().stripLeading());
		console.println();

		return failedCmd.getExitCodeExceptionMapper() != null ? failedCmd.getExitCodeExceptionMapper().getExitCode(ex)
				: failedCmd.getCommandSpec().exitCodeOnInvalidInput();
	}

	@Override
	public int handleExecutionException(Exception ex, CommandLine commandLine, ParseResult fullParseResult) {
		console.printlnError(ex.getMessage());
		log.error(ex.getMessage(), ex);
		return -1;
	}

}
