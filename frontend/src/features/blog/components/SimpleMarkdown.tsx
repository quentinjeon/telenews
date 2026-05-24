'use client';

import { Fragment } from 'react';

/**
 * 외부 의존성 없이 헤더(`#`, `##`, `###`), **굵게**, *기울임*, `inline`, 링크,
 * 글머리표(`- `, `* `, `1. `), 인용(`> `), 줄바꿈만 처리하는 미니 파서.
 *
 * agent-serve 가 발행하는 글은 일반적으로 간단한 마크다운이므로 충분.
 * 더 정교한 요구가 생기면 react-markdown 도입.
 */

interface Props {
  content: string;
}

type Block =
  | { kind: 'h1' | 'h2' | 'h3' | 'p' | 'quote'; text: string }
  | { kind: 'ul' | 'ol'; items: string[] }
  | { kind: 'hr' };

function parseBlocks(src: string): Block[] {
  const lines = src.replace(/\r\n/g, '\n').split('\n');
  const blocks: Block[] = [];
  let paragraph: string[] = [];
  let listKind: 'ul' | 'ol' | null = null;
  let listItems: string[] = [];

  const flushParagraph = () => {
    if (paragraph.length > 0) {
      blocks.push({ kind: 'p', text: paragraph.join(' ').trim() });
      paragraph = [];
    }
  };
  const flushList = () => {
    if (listKind && listItems.length > 0) {
      blocks.push({ kind: listKind, items: listItems });
    }
    listKind = null;
    listItems = [];
  };

  for (const raw of lines) {
    const line = raw.trimEnd();

    if (line.trim() === '') {
      flushParagraph();
      flushList();
      continue;
    }

    if (/^---+$/.test(line.trim())) {
      flushParagraph();
      flushList();
      blocks.push({ kind: 'hr' });
      continue;
    }

    const h3 = line.match(/^###\s+(.*)$/);
    const h2 = line.match(/^##\s+(.*)$/);
    const h1 = line.match(/^#\s+(.*)$/);
    if (h3) {
      flushParagraph();
      flushList();
      blocks.push({ kind: 'h3', text: h3[1] });
      continue;
    }
    if (h2) {
      flushParagraph();
      flushList();
      blocks.push({ kind: 'h2', text: h2[1] });
      continue;
    }
    if (h1) {
      flushParagraph();
      flushList();
      blocks.push({ kind: 'h1', text: h1[1] });
      continue;
    }

    const quote = line.match(/^>\s?(.*)$/);
    if (quote) {
      flushParagraph();
      flushList();
      blocks.push({ kind: 'quote', text: quote[1] });
      continue;
    }

    const ul = line.match(/^[-*]\s+(.*)$/);
    const ol = line.match(/^\d+\.\s+(.*)$/);
    if (ul) {
      flushParagraph();
      if (listKind !== 'ul') flushList();
      listKind = 'ul';
      listItems.push(ul[1]);
      continue;
    }
    if (ol) {
      flushParagraph();
      if (listKind !== 'ol') flushList();
      listKind = 'ol';
      listItems.push(ol[1]);
      continue;
    }

    flushList();
    paragraph.push(line.trim());
  }
  flushParagraph();
  flushList();
  return blocks;
}

/** 인라인 토큰: **bold**, *italic*, `code`, [text](url) */
function renderInline(text: string, keyPrefix: string): React.ReactNode {
  const out: React.ReactNode[] = [];
  // 정규식 한 번에 처리: 그룹 우선순위 = code → link → bold → italic
  const re = /(`[^`]+`)|(\[[^\]]+\]\([^)]+\))|(\*\*[^*]+\*\*)|(\*[^*]+\*)/g;
  let last = 0;
  let m: RegExpExecArray | null;
  let i = 0;
  while ((m = re.exec(text)) !== null) {
    if (m.index > last) {
      out.push(<Fragment key={`${keyPrefix}-t-${i++}`}>{text.slice(last, m.index)}</Fragment>);
    }
    const token = m[0];
    if (token.startsWith('`')) {
      out.push(
        <code
          key={`${keyPrefix}-c-${i++}`}
          className="rounded bg-muted px-1 py-0.5 text-[0.9em] font-mono"
        >
          {token.slice(1, -1)}
        </code>,
      );
    } else if (token.startsWith('[')) {
      const linkMatch = token.match(/^\[([^\]]+)\]\(([^)]+)\)$/);
      if (linkMatch) {
        out.push(
          <a
            key={`${keyPrefix}-l-${i++}`}
            href={linkMatch[2]}
            target="_blank"
            rel="noopener noreferrer"
            className="text-primary underline-offset-2 hover:underline"
          >
            {linkMatch[1]}
          </a>,
        );
      }
    } else if (token.startsWith('**')) {
      out.push(
        <strong key={`${keyPrefix}-b-${i++}`} className="font-semibold">
          {token.slice(2, -2)}
        </strong>,
      );
    } else if (token.startsWith('*')) {
      out.push(
        <em key={`${keyPrefix}-i-${i++}`}>{token.slice(1, -1)}</em>,
      );
    }
    last = m.index + token.length;
  }
  if (last < text.length) {
    out.push(<Fragment key={`${keyPrefix}-t-${i++}`}>{text.slice(last)}</Fragment>);
  }
  return out;
}

export function SimpleMarkdown({ content }: Props) {
  const blocks = parseBlocks(content);
  return (
    <div className="space-y-4 text-sm leading-relaxed text-foreground sm:text-[15px]">
      {blocks.map((b, idx) => {
        const key = `b-${idx}`;
        switch (b.kind) {
          case 'h1':
            return (
              <h1 key={key} className="mt-6 text-xl font-bold tracking-tight sm:text-2xl">
                {renderInline(b.text, key)}
              </h1>
            );
          case 'h2':
            return (
              <h2 key={key} className="mt-6 text-lg font-bold tracking-tight sm:text-xl">
                {renderInline(b.text, key)}
              </h2>
            );
          case 'h3':
            return (
              <h3 key={key} className="mt-4 text-base font-semibold sm:text-lg">
                {renderInline(b.text, key)}
              </h3>
            );
          case 'p':
            return <p key={key}>{renderInline(b.text, key)}</p>;
          case 'quote':
            return (
              <blockquote
                key={key}
                className="border-l-4 border-primary/40 bg-muted/40 px-4 py-2 italic text-muted-foreground"
              >
                {renderInline(b.text, key)}
              </blockquote>
            );
          case 'ul':
            return (
              <ul key={key} className="list-disc space-y-1 pl-6">
                {b.items.map((it, i) => (
                  <li key={`${key}-${i}`}>{renderInline(it, `${key}-${i}`)}</li>
                ))}
              </ul>
            );
          case 'ol':
            return (
              <ol key={key} className="list-decimal space-y-1 pl-6">
                {b.items.map((it, i) => (
                  <li key={`${key}-${i}`}>{renderInline(it, `${key}-${i}`)}</li>
                ))}
              </ol>
            );
          case 'hr':
            return <hr key={key} className="border-border" />;
        }
      })}
    </div>
  );
}
