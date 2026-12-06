// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

import {describe, expect, it} from 'vitest';
import {CATEGORY_NAMES, READS_NAMES, SEVERITIES, SEVERITY_NAMES, SEVERITY_WEIGHTS} from '../ruleLabels';

describe('rule labels', () => {
  it('lists severities from most to least severe', () => {
    expect(SEVERITIES).toEqual(['BLOCKER', 'MAJOR', 'MINOR', 'INFO']);
  });

  it('names every severity in sentence case', () => {
    for (const severity of SEVERITIES) {
      expect(SEVERITY_NAMES[severity]).toBe(severity.charAt(0) + severity.slice(1).toLowerCase());
    }
  });

  it('gives every severity a score weight, with INFO listed but unweighted', () => {
    expect(SEVERITY_WEIGHTS).toEqual({BLOCKER: '10', MAJOR: '7.5', MINOR: '5', INFO: '0, listed only'});
  });

  it('names each category used in rule front matter', () => {
    expect(CATEGORY_NAMES.CODE_QUALITY).toBe('Code quality');
    expect(Object.keys(CATEGORY_NAMES)).toHaveLength(8);
  });

  it('names each kind of input a rule reads', () => {
    expect(READS_NAMES.BASELINE).toBe('Previous OpenAPI document');
    expect(Object.keys(READS_NAMES)).toHaveLength(6);
  });
});
