// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

import {describe, expect, it} from 'vitest';
import {CATEGORY_ORDER, readRules, ruleFiles} from '../rules';

describe('rule front matter reader', () => {
  it('finds one page per rule and sorts them by rule ID', () => {
    const files = ruleFiles();

    expect(files.length).toBeGreaterThan(0);
    expect(files).toEqual([...files].sort());
    for (const file of files) {
      expect(file).toMatch(/^BQ-[A-Z]{3}-\d{3}\.md$/);
    }
  });

  it('reads each rule page into the catalogue shape', () => {
    const rules = readRules();

    expect(rules).toHaveLength(ruleFiles().length);
    for (const rule of rules) {
      expect(rule.id).toMatch(/^BQ-[A-Z]{3}-\d{3}$/);
      expect(rule.title).not.toMatch(/^BQ-/);
    }
  });

  it('keeps only what the check describes, without the rule ID prefix', () => {
    const rules = readRules();
    const first = rules[0];

    expect(first.title.length).toBeGreaterThan(0);
    expect(first.title.startsWith(`${first.id}: `)).toBe(false);
  });

  it('uses only categories that have a sidebar position', () => {
    for (const rule of readRules()) {
      expect(CATEGORY_ORDER).toContain(rule.category);
    }
  });

});
