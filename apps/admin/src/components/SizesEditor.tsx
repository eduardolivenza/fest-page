'use client';

import { useState } from 'react';

export interface SizeRow {
  width: number;
  length: number;
  price: number;
}

interface SizesEditorProps {
  initial?: SizeRow[];
  name?: string;
}

const SIZED_CATEGORIES = ['BED', 'MATTRESS', 'PILLOW'];
const NUMBER_INPUT =
  'w-full min-w-0 rounded-sm border border-gray-200 px-2 py-1 outline-hidden focus:border-brand-blue-400';

export function SizesEditor({ initial = [], name = 'sizes' }: SizesEditorProps) {
  const [rows, setRows] = useState<SizeRow[]>(initial);

  function addRow() {
    setRows((prev) => [...prev, { width: 90, length: 190, price: 0 }]);
  }

  function removeRow(index: number) {
    setRows((prev) => prev.filter((_, i) => i !== index));
  }

  function updateRow(index: number, field: keyof SizeRow, value: number) {
    setRows((prev) => prev.map((row, i) => (i === index ? { ...row, [field]: value } : row)));
  }

  return (
    <div className="space-y-3">
      <div className="flex items-center justify-between">
        <span className="text-sm font-medium text-gray-700">Medidas disponibles</span>
        <button
          type="button"
          onClick={addRow}
          className="rounded-lg border border-brand-blue-200 px-3 py-1 text-xs font-medium text-brand-blue-700 hover:bg-brand-blue-50"
        >
          + Añadir medida
        </button>
      </div>

      {rows.length === 0 && (
        <p className="rounded-lg bg-gray-50 px-4 py-3 text-sm text-gray-400">
          Sin medidas. Añade una para ofrecer tallas específicas.
        </p>
      )}

      {rows.length > 0 && (
        // A grid, not a table: three number inputs and a remove button fit a phone-width form.
        <div className="rounded-lg border border-gray-100 bg-white text-sm">
          <div className="grid grid-cols-[1fr_1fr_1.4fr_2rem] gap-2 bg-gray-50 px-3 py-2 text-xs font-semibold uppercase tracking-wider text-gray-500">
            <span>Ancho (cm)</span>
            <span>Largo (cm)</span>
            <span>Precio (€)</span>
            <span />
          </div>
          <ul className="divide-y divide-gray-50">
            {rows.map((row, i) => (
              <li key={i} className="grid grid-cols-[1fr_1fr_1.4fr_2rem] items-center gap-2 px-3 py-2">
                <input
                  type="number" min="1" required aria-label={`Ancho medida ${i + 1}`}
                  value={row.width}
                  onChange={(e) => updateRow(i, 'width', parseInt(e.target.value, 10))}
                  className={NUMBER_INPUT}
                />
                <input
                  type="number" min="1" required aria-label={`Largo medida ${i + 1}`}
                  value={row.length}
                  onChange={(e) => updateRow(i, 'length', parseInt(e.target.value, 10))}
                  className={NUMBER_INPUT}
                />
                <input
                  type="number" min="0" step="0.01" required aria-label={`Precio medida ${i + 1}`}
                  value={row.price}
                  onChange={(e) => updateRow(i, 'price', parseFloat(e.target.value))}
                  className={NUMBER_INPUT}
                />
                <button
                  type="button"
                  onClick={() => removeRow(i)}
                  className="h-8 w-8 text-red-400 hover:text-red-600"
                  aria-label="Eliminar medida"
                >
                  ✕
                </button>
              </li>
            ))}
          </ul>
        </div>
      )}

      {/* Serialized value read by the form handler */}
      <input type="hidden" name={name} value={JSON.stringify(rows)} />
    </div>
  );
}

export { SIZED_CATEGORIES };
