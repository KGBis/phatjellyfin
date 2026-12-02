package io.github.kgbis.phatjellyfin.importer.model;

import lombok.Builder;

import java.util.Set;

@Builder
public record CommonTags(Integer trackNumber, Integer discNumber, Integer productionYear, Set<String> genres) {
}
