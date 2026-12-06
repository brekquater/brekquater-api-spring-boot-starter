// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

import React from 'react';
import {renderToStaticMarkup} from 'react-dom/server';
import {describe, expect, it, vi} from 'vitest';

const RULES = [
  {id: 'BQ-SEC-001', title: 'Operations declare auth', severity: 'BLOCKER', category: 'SECURITY', reads: 'OPENAPI'},
  {id: 'BQ-DOC-001', title: 'Operations have a summary', severity: 'MINOR', category: 'DOCUMENTATION', reads: 'OPENAPI'},
];

vi.mock('@docusaurus/useGlobalData', () => ({
  usePluginData: () => ({rules: RULES}),
}));
vi.mock('@docusaurus/router', () => ({
  useLocation: () => ({search: ''}),
}));
vi.mock('@docusaurus/Link', () => ({
  default: ({to, children}: {to: string; children: React.ReactNode}) => <a href={to}>{children}</a>,
}));

import RuleCatalogue from '../RuleCatalogue';

describe('RuleCatalogue', () => {
  it('starts with every rule shown and the All category selected', () => {
    const html = renderToStaticMarkup(<RuleCatalogue />);

    expect(html).toContain('aria-label="Rules"');
    expect(html).toContain('BQ-SEC-001');
    expect(html).toContain('BQ-DOC-001');
    expect(html).toMatch(/aria-pressed="true">All</);
    expect(html).not.toMatch(/aria-pressed="true">Security</);
  });

  it('offers a button only for each category that has rules', () => {
    const html = renderToStaticMarkup(<RuleCatalogue />);

    expect(html).toContain('>Security<');
    expect(html).toContain('>Documentation<');
    expect(html).not.toContain('>Testing<');
  });
});
