import CrudPage from '../components/CrudPage.jsx';
import { Badge } from '../components/ui.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { canWrite } from '../utils/permissions.js';
import { fmtMoney } from '../utils/format.js';

const STATUS = [{ value: 'ACTIVE', label: 'Active' }, { value: 'INACTIVE', label: 'Inactive' }];
const LEVELS = [{ value: 'BEGINNER', label: 'Beginner' }, { value: 'INTERMEDIATE', label: 'Intermediate' }, { value: 'ADVANCED', label: 'Advanced' }];

const fields = [
  { name: 'code', label: 'Course code', required: true, maxLength: 20, placeholder: 'e.g. CS101' },
  { name: 'name', label: 'Course name', required: true, maxLength: 150 },
  { name: 'durationMonths', label: 'Duration (months)', type: 'number', required: true, min: 1, max: 120 },
  { name: 'fee', label: 'Fee (₹)', type: 'number', required: true, min: 0, step: '0.01' },
  { name: 'level', label: 'Level', type: 'select', required: true, options: LEVELS, default: 'BEGINNER' },
  { name: 'status', label: 'Status', type: 'select', required: true, options: STATUS, default: 'ACTIVE' },
  { name: 'description', label: 'Description', type: 'textarea', maxLength: 2000 },
];

const columns = [
  { key: 'code', label: 'Code', render: (r) => <span className="font-mono text-xs text-cyan">{r.code}</span> },
  { key: 'name', label: 'Course', render: (r) => <span className="font-medium">{r.name}</span> },
  { key: 'durationMonths', label: 'Duration', render: (r) => `${r.durationMonths} month${r.durationMonths === 1 ? '' : 's'}` },
  { key: 'level', label: 'Level', render: (r) => <Badge value={r.level} /> },
  { key: 'fee', label: 'Fee', render: (r) => fmtMoney(r.fee) },
  { key: 'status', label: 'Status', render: (r) => <Badge value={r.status} /> },
];

export default function Courses() {
  const { user } = useAuth();
  return (
    <CrudPage title="Courses" subtitle="Programs offered across all branches" entity="Course" endpoint="/courses"
      columns={columns} fields={fields} searchPlaceholder="Search by name or code…"
      filters={[{ name: 'status', label: 'All statuses', options: STATUS }]}
      canWrite={canWrite(user.role, 'courses')} rowName={(r) => r.name}
      details={(r) => [
        { label: 'Code', value: r.code }, { label: 'Name', value: r.name },
        { label: 'Duration', value: `${r.durationMonths} months` }, { label: 'Fee', value: fmtMoney(r.fee) },
        { label: 'Level', value: <Badge value={r.level} /> }, { label: 'Status', value: <Badge value={r.status} /> },
        { label: 'Description', value: r.description },
      ]} />
  );
}
