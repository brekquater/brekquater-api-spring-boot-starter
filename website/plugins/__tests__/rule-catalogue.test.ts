// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

import {describe, expect, it, vi} from 'vitest';
import ruleCataloguePlugin from '../rule-catalogue';
import {readRules} from '../rules';

describe('rule catalogue plugin', () => {
  it('loads every rule from the front matter', async () => {
    const plugin = ruleCataloguePlugin();

    await expect(plugin.loadContent?.()).resolves.toEqual(readRules());
  });

  it('publishes the loaded rules as global data for the catalogue page', async () => {
    const plugin = ruleCataloguePlugin();
    const setGlobalData = vi.fn();
    const content = readRules();

    await plugin.contentLoaded?.({content, actions: {setGlobalData}} as never);

    expect(setGlobalData).toHaveBeenCalledWith({rules: content});
  });

  it('watches the rule pages so a change rebuilds the catalogue', () => {
    const paths = ruleCataloguePlugin().getPathsToWatch?.() ?? [];

    expect(paths).toHaveLength(1);
    expect(paths[0].endsWith('*.md')).toBe(true);
    expect(paths[0]).toContain('rules');
  });
});
