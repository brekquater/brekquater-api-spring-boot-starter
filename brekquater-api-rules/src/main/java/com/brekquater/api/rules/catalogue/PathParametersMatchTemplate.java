// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiParameter;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.OperationRule;
import com.brekquater.api.rules.Severity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * BQ-API-006: every {@code {name}} in a path has a path parameter of that name, and every path parameter is in the
 * path. OpenAPI requires both, and generated clients and validators cannot work with a document that breaks either.
 */
public final class PathParametersMatchTemplate extends OperationRule {

    private static final Pattern TEMPLATE = Pattern.compile("\\{([^}]+)}");
    private static final String PATH_LOCATION = "path";

    @Override
    public String id() {
        return "BQ-API-006";
    }

    @Override
    public Severity severity() {
        return Severity.MINOR;
    }

    @Override
    public Category category() {
        return Category.DESIGN;
    }

    @Override
    protected Optional<Explanation> check(ApiOperation operation) {
        Set<String> inPath = namesIn(operation.path());
        Set<String> declared = declaredPathParameters(operation);
        List<String> problems = new ArrayList<>();
        inPath.stream()
                .filter(name -> !declared.contains(name))
                .forEach(name -> problems.add(
                        "The path has {" + name + "}, but the operation declares no path parameter named " + name + "."));
        declared.stream()
                .filter(name -> !inPath.contains(name))
                .forEach(name -> problems.add(
                        "The operation declares the path parameter " + name + ", which is not in the path."));
        return problems.isEmpty() ? Optional.empty() : Optional.of(explain(problems));
    }

    private static Explanation explain(List<String> problems) {
        return new Explanation(
                String.join(" ", problems),
                "Declare every {name} of the mapping with @PathVariable (or @Parameter(in = ParameterIn.PATH)), and "
                        + "do not hide it with @Parameter(hidden = true).");
    }

    private static Set<String> namesIn(String path) {
        Set<String> names = new TreeSet<>();
        Matcher matcher = TEMPLATE.matcher(path);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    private static Set<String> declaredPathParameters(ApiOperation operation) {
        Set<String> names = new TreeSet<>();
        operation.parameters().stream()
                .filter(parameter -> PATH_LOCATION.equals(parameter.location()))
                .map(ApiParameter::name)
                .forEach(names::add);
        return names;
    }
}
