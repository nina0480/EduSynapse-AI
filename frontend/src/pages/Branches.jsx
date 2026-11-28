import CrudPage from '../components/CrudPage.jsx';
import { Badge } from '../components/ui.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { canWrite } from '../utils/permissions.js';
import { fmtDate } from '../utils/format.js';

const PHONE = /^[0-9+\-\s()]{7,20}$/;
const STATUS = [{ value: 'ACTIVE', label: 'Active' }, { value: 'INACTIVE', label: 'Inactive' }];

const fields = [
  { name: 'code', label: 'Branch code', required: true, maxLength: 20, placeholder: 'e.g. CHN01' },
  { name: 'name', label: 'Branch name', required: true, maxLength: 120 },
  { name: 'city', label: 'City', required: true, maxLength: 80 },
  { name: 'state', label: 'State', maxLength: 80 },
  { name: 'address', label: 'Address', type: 'textarea', maxLength: 255 },
  { name: 'phone', label: 'Phone', pattern: PHONE, patternMessage: 'Enter a valid phone number' },
  { name: 'email', label: 'Email', type: 'email' },
  { name: 'managerName', label: 'Branch manager', maxLength: 100 },
  { name: 'capacity', label: 'Student capacity', type: 'number', required: true, min: 1, max: 100000, default: 100 },
  { name: 'establishedOn', label: 'Established on', type: 'date' },
  { name: 'status', label: 'Status', type: 'select', required: true, options: STATUS, default: 'ACTIVE' },
];

const columns = [
  { key: 'code', label: 'Code', render: (r) => <span className="font-mono text-xs text-cyan">{r.code}</span> },
  { key: 'name', label: 'Branch', render: (r) => <div><div className="font-medium">{r.name}</div><div className="text-xs text-ink-muted">{r.city}{r.state ? `, ${r.state}` : ''}</div></div> },
  { key: 'managerName', label: 'Manager' },
  { key: 'studentCount', label: 'Students', render: (r) => `${r.studentCount} / ${r.capacity}` },
  { key: 'facultyCount', label: 'Faculty' },
  { key: 'status', label: 'Status', render: (r) => <Badge value={r.status} /> },
];

export default function Branches() {
  const { user } = useAuth();
  return (
    <CrudPage title="Branches" subtitle="Franchise locations and their capacity" entity="Branch" endpoint="/branches"
      columns={columns} fields={fields} searchPlaceholder="Search by name, code or city…"
      filters={[{ name: 'status', label: 'All statuses', options: STATUS }]}
      canWrite={canWrite(user.role, 'branches')} rowName={(r) => r.name}
      details={(r) => [
        { label: 'Code', value: r.code }, { label: 'Name', value: r.name }, { label: 'City', value: r.city }, { label: 'State', value: r.state },
        { label: 'Address', value: r.address }, { label: 'Phone', value: r.phone }, { label: 'Email', value: r.email },
        { label: 'Manager', value: r.managerName }, { label: 'Capacity', value: r.capacity },
        { label: 'Students enrolled', value: r.studentCount }, { label: 'Faculty', value: r.facultyCount },
        { label: 'Established', value: fmtDate(r.establishedOn) }, { label: 'Status', value: <Badge value={r.status} /> },
      ]} />
  );
}
