// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

import {defineConfig} from 'vitest/config';

export default defineConfig({
  // Docusaurus's tsconfig sets "jsx": "preserve" for its own bundler; the tests need JSX compiled.
  oxc: {jsx: {runtime: 'automatic'}},
});
