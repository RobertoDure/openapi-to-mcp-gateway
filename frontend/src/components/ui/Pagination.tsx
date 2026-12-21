import { ChevronLeft, ChevronRight } from 'lucide-react';
import { Button } from './Button';
import { formatNumber } from '@/lib/format';

export function Pagination({
  page,
  size,
  total,
  onPage,
  label = 'items',
}: {
  page: number;
  size: number;
  total: number;
  onPage: (page: number) => void;
  label?: string;
}) {
  const pageCount = Math.max(1, Math.ceil(total / size));
  const from = total === 0 ? 0 : page * size + 1;
  const to = Math.min(page * size + size, total);
  return (
    <div className="table-foot">
      <span className="muted">
        {total === 0
          ? `No ${label}`
          : `Showing ${formatNumber(from)}–${formatNumber(to)} of ${formatNumber(total)}`}
      </span>
      <div className="pager">
        <Button
          variant="quiet"
          size="sm"
          icon={ChevronLeft}
          onClick={() => onPage(page - 1)}
          disabled={page <= 0}
        >
          Previous
        </Button>
        <span className="page-num" aria-current="page">
          {page + 1} / {pageCount}
        </span>
        <Button
          variant="quiet"
          size="sm"
          onClick={() => onPage(page + 1)}
          disabled={page + 1 >= pageCount}
        >
          Next
          <ChevronRight aria-hidden="true" />
        </Button>
      </div>
    </div>
  );
}
