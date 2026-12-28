/*
 * Copyright 2021-2026 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * https://www.eclipse.org/legal/epl-v20.html
 */

package org.junit.support.testng.engine;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.junit.platform.commons.support.ReflectionSupport;
import org.testng.ITestNGListener;
import org.testng.TestNG;

/**
 * Uses the public setters of {@link TestNG}: since TestNG 8, the command line classes are in a separate artifact that
 * may be missing.
 */
class TestNGCliConfigurer_7_13 {

	static boolean isSupported() {
		return ReflectionSupport.findMethod(TestNG.class, "setCommandLineMethods", List.class).isPresent();
	}

	static TestNG configure(TestNGCliConfig config) {
		TestNG testNG = new TestNG();
		testNG.setGroups(config.groups);
		testNG.setExcludedGroups(config.excludedGroups);
		if (config.listener != null) {
			testNG.setListenerClasses(loadListenerClasses(config.listener));
		}
		invoke(testNG, "setCommandLineMethods", new Class<?>[] { List.class }, config.commandLineMethods);
		// TestNG 7.13 reports a throwing data provider as skipped by default; keep the 7.6+ behavior
		// See https://github.com/testng-team/testng/pull/3588
		invoke(testNG, "propagateDataProviderFailureAsTestFailure", new Class<?>[0]);
		return testNG;
	}

	private static List<Class<? extends ITestNGListener>> loadListenerClasses(String names) {
		List<Class<? extends ITestNGListener>> classes = new ArrayList<>();
		for (String name : names.split(names.contains(",") ? "," : ";")) {
			Class<?> clazz = ReflectionSupport.tryToLoadClass(name.trim()) //
					.getOrThrow(cause -> new IllegalArgumentException("Failed to load listener class: " + name, cause));
			if (ITestNGListener.class.isAssignableFrom(clazz)) {
				classes.add(clazz.asSubclass(ITestNGListener.class));
			}
		}
		return classes;
	}

	// The engine is compiled against an older version of TestNG that does not have these methods.
	private static void invoke(TestNG testNG, String name, Class<?>[] parameterTypes, Object... args) {
		Method method = ReflectionSupport.findMethod(TestNG.class, name, parameterTypes) //
				.orElseThrow(() -> new IllegalStateException("TestNG has no method named " + name));
		ReflectionSupport.invokeMethod(method, testNG, args);
	}
}
