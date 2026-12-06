// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import java.lang.reflect.Field;

/** Sets the parameters of a goal the way Maven does, by name, because they are private fields. */
final class MojoConfiguration {

    private MojoConfiguration() {}

    static void set(Object mojo, String parameter, Object value) {
        try {
            Field field = fieldNamed(mojo.getClass(), parameter);
            field.setAccessible(true);
            field.set(mojo, value);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("No parameter " + parameter, failure);
        }
    }

    private static Field fieldNamed(Class<?> type, String name) throws NoSuchFieldException {
        try {
            return type.getDeclaredField(name);
        } catch (NoSuchFieldException notHere) {
            if (type.getSuperclass() == null) {
                throw notHere;
            }
            return fieldNamed(type.getSuperclass(), name);
        }
    }
}
