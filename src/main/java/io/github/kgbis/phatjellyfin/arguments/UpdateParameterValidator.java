package io.github.kgbis.phatjellyfin.arguments;

import com.beust.jcommander.IParametersValidator;
import com.beust.jcommander.ParameterException;
import io.github.kgbis.phatjellyfin.importer.Mp3Tags;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public class UpdateParameterValidator implements IParametersValidator {

	@Override
	public void validate(Map<String, Object> parameters) throws ParameterException {
		Object o = parameters.get("--update");
		if (o == null)
			return;

		@SuppressWarnings("unchecked")
		List<String> list = new ArrayList<>((Collection<String>) o);

		// First check: All entries valid
		for (String s : list) {
			if (!Mp3Tags.isValidArgument(s)) {
				throw new ParameterException("Invalid value '" + s + "'.\nMust be one of: " + Mp3Tags.getArguments());
			}
		}

		String allTagArgument = Mp3Tags.ALL_TAG.getArgument();
		boolean isAll = list.stream().anyMatch(s -> s.equals(allTagArgument));
		if(isAll && list.size() > 1) {
			throw new ParameterException("'%s' cannot be combined with other values".formatted(allTagArgument));
		}
	}

}
