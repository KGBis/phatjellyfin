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

import com.google.inject.Injector;
import lombok.extern.slf4j.Slf4j;
import picocli.CommandLine;

import java.util.Collection;

@Slf4j
public class PicocliGuiceFactory implements CommandLine.IFactory {

	private final Injector injector;

	public PicocliGuiceFactory(Injector injector) {
		this.injector = injector;
	}

	@Override
	public <K> K create(Class<K> cls) throws Exception {
		if (Collection.class.isAssignableFrom(cls)) {
			return CommandLine.defaultFactory().create(cls);
		}

		try {
			return injector.getInstance(cls);
		}
		catch (Exception e) {
			log.error(e.getMessage(), e);
			return CommandLine.defaultFactory().create(cls);
		}
	}

}
