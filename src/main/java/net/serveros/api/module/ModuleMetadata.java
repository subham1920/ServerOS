package net.serveros.api.module;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable metadata declaring module characteristics and dependencies.
 *
 * @param id                   Unique identifier (e.g. "homes", "tpa")
 * @param displayName          Human-readable display name
 * @param description          Brief summary of functionality
 * @param version              Module version string
 * @param dependencies         Required module IDs that must load and enable before this module
 * @param optionalDependencies Optional module IDs that enable before this module if present
 */
public record ModuleMetadata(
        String id,
        String displayName,
        String description,
        String version,
        List<String> dependencies,
        List<String> optionalDependencies
) {
    public ModuleMetadata {
        Objects.requireNonNull(id, "Module id cannot be null");
        Objects.requireNonNull(displayName, "Module displayName cannot be null");
        Objects.requireNonNull(description, "Module description cannot be null");
        Objects.requireNonNull(version, "Module version cannot be null");
        dependencies = dependencies == null ? List.of() : Collections.unmodifiableList(List.copyOf(dependencies));
        optionalDependencies = optionalDependencies == null ? List.of() : Collections.unmodifiableList(List.copyOf(optionalDependencies));
    }

    public static Builder builder(String id, String displayName) {
        return new Builder(id, displayName);
    }

    public static class Builder {
        private final String id;
        private final String displayName;
        private String description = "";
        private String version = "1.0.0";
        private List<String> dependencies = List.of();
        private List<String> optionalDependencies = List.of();

        private Builder(String id, String displayName) {
            this.id = id;
            this.displayName = displayName;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder version(String version) {
            this.version = version;
            return this;
        }

        public Builder dependencies(List<String> dependencies) {
            this.dependencies = dependencies;
            return this;
        }

        public Builder optionalDependencies(List<String> optionalDependencies) {
            this.optionalDependencies = optionalDependencies;
            return this;
        }

        public ModuleMetadata build() {
            return new ModuleMetadata(id, displayName, description, version, dependencies, optionalDependencies);
        }
    }
}
