import useFetch from '../hooks/useFetch.js';
import { api } from '../services/api.js';

/** <select> fed by static `options` ([{value,label}]) or loaded from the API via `source` ({endpoint, value, label}). */
export default function OptionSelect({ value, onChange, options, source, placeholder = 'Select…', className = 'input', error, disabled, ...rest }) {
  const remote = useFetch(() => (source ? api.get(source.endpoint, source.params) : Promise.resolve([])), [source?.endpoint, JSON.stringify(source?.params)]);
  const opts = options || (remote.data || []).map((r) => ({ value: r[source.value || 'id'], label: typeof source.label === 'function' ? source.label(r) : r[source.label || 'name'] }));
  return (
    <select {...rest} value={value ?? ''} disabled={disabled || (!!source && remote.loading)} onChange={(e) => onChange(e.target.value)}
      className={`${className} ${error ? 'input-error' : ''}`} aria-invalid={!!error}>
      <option value="">{source && remote.loading ? 'Loading…' : source && remote.error ? 'Failed to load options' : placeholder}</option>
      {opts.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
    </select>
  );
}
