import { useEffect, useState } from 'react';
import { Button, EmptyState } from './ui.jsx';

const PAGE = 10;

/** columns: [{key, label, render?(row), className?}]. `actions(row)` renders the last cell. */
export default function DataTable({ columns, rows, actions, empty }) {
  const [page, setPage] = useState(0);
  const pages = Math.max(1, Math.ceil(rows.length / PAGE));
  useEffect(() => { if (page >= pages) setPage(pages - 1); }, [pages, page]);
  if (rows.length === 0) return empty || <EmptyState />;
  const slice = rows.slice(page * PAGE, page * PAGE + PAGE);
  return (
    <>
      <div className="overflow-x-auto">
        <table className="w-full min-w-[640px] text-left text-sm">
          <thead>
            <tr className="border-b border-navy-line text-xs uppercase tracking-wide text-ink-muted">
              {columns.map((c) => <th key={c.key} className="whitespace-nowrap px-4 py-3 font-medium">{c.label}</th>)}
              {actions && <th className="px-4 py-3 text-right font-medium">Actions</th>}
            </tr>
          </thead>
          <tbody>
            {slice.map((row) => (
              <tr key={row.id} className="border-b border-navy-line/60 transition hover:bg-navy-raised/60">
                {columns.map((c) => <td key={c.key} className={`px-4 py-3 align-middle ${c.className || ''}`}>{c.render ? c.render(row) : (row[c.key] ?? '—')}</td>)}
                {actions && <td className="whitespace-nowrap px-4 py-3 text-right">{actions(row)}</td>}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="flex items-center justify-between border-t border-navy-line px-4 py-3 text-xs text-ink-muted">
        <span>{page * PAGE + 1}–{Math.min(rows.length, page * PAGE + PAGE)} of {rows.length}</span>
        <div className="flex gap-2">
          <Button variant="secondary" size="sm" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button>
          <Button variant="secondary" size="sm" disabled={page >= pages - 1} onClick={() => setPage(page + 1)}>Next</Button>
        </div>
      </div>
    </>
  );
}
