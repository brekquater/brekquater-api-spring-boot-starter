// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

import React from 'react';
import {renderToStaticMarkup} from 'react-dom/server';
import {beforeEach, describe, expect, it, vi} from 'vitest';

const docState = vi.hoisted(() => ({frontMatter: {} as Record<string, string>}));

vi.mock('@docusaurus/plugin-content-docs/client', () => ({
  useDoc: () => ({frontMatter: docState.frontMatter}),
}));
vi.mock('@docusaurus/Link', () => ({
  default: ({to, children}: {to: string; children: React.ReactNode}) => <a href={to}>{children}</a>,
}));

import RuleFacts from '../RuleFacts';

const SECURITY_RULE = {rule_id: 'BQ-SEC-001', severity: 'BLOCKER', category: 'SECURITY', reads: 'OPENAPI'};

function renderFacts(frontMatter: Record<string, string>): string {
  docState.frontMatter = frontMatter;
  return renderToStaticMarkup(<RuleFacts />);
}

describe('RuleFacts', () => {
  beforeEach(() => {
    docState.frontMatter = {};
  });

  it('renders nothing on a page that is not a rule', () => {
    expect(renderFacts({title: 'Getting started'})).toBe('');
  });

  it('shows the rule ID in a code element', () => {
    expect(renderFacts(SECURITY_RULE)).toContain('<code>BQ-SEC-001</code>');
  });

  it('shows the severity name, its chip class and its weight', () => {
    const html = renderFacts(SECURITY_RULE);

    expect(html).toContain('bq-chip bq-chip--blocker');
    expect(html).toContain('>Blocker</span>');
    expect(html).toContain('weight 10');
  });

  it('links the category to the catalogue filtered by it', () => {
    expect(renderFacts(SECURITY_RULE)).toContain('href="/rules/?category=SECURITY">Security</a>');
  });

  it('falls back to the raw category when it has no display name', () => {
    expect(renderFacts({...SECURITY_RULE, category: 'NEW_ONE'})).toContain('>NEW_ONE</a>');
  });

  it('names the input the rule reads, or shows the raw value if unknown', () => {
    expect(renderFacts(SECURITY_RULE)).toContain('<dd>OpenAPI document</dd>');
    expect(renderFacts({...SECURITY_RULE, reads: 'SOMETHING'})).toContain('<dd>SOMETHING</dd>');
  });
});
