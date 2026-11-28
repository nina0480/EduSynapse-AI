import CrudPage from '../components/CrudPage.jsx';
import { Badge } from '../components/ui.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { canWrite } from '../utils/permissions.js';
import { fmtDate } from '../utils/format.js';

const PHONE = /^[0-9+\-\s()]{7,20}$/;
const STATUS = [{ value: 'ACTIVE', label: 'Active' }, { value: 'INACTIVE', label: 'Inactive' }];
const BRANCHES = { endpoint: '/branches', value: 'id', label: 'name' };

const fields = [
  { name: 'employeeCode', label: 'Employee code', required: true, maxLength: 20, placeholder: 'e.g. FAC013' },
  { name: 'name', label: 'Full name', required: true, maxLength: 100 },
  { name: 'email', label: 'Email', type: 'email', required: true },
  { name: 'phone', label: 'Phone', pattern: PHONE, patternMessage: 'Enter a valid phone number' },
  { name: 'specialization', label: 'Specialization', maxLength: 120 },
  { name: 'designation', label: 'Designation', maxLength: 80 },
  { name: 'branchId', label: 'Branch', type: 'select', required: true, source: BRANCHES, asNumber: true },
  { name: 'joinedOn', label: 'Joined on', type: 'date' },
  { name: 'status', label: 'Status', type: 'select', required: true, options: STATUS, default: 'ACTIVE' },
];

const columns = [
  { key: 'employeeCode', label: 'Code', render: (r) => <span className="font-mono text-xs text-cyan">{r.employeeCode}</span> },
  { key: 'name', label: 'Faculty', render: (r) => <div><div className="font-medium">{r.name}</div><div className="text-xs text-ink-muted">{r.email}</div></div> },
  { key: 'specialization', label: 'Specialization' },
  { key: 'branchName', label: 'Branch' },
  { key: 'status', label: 'Status', render: (r) => <Badge value={r.status} /> },
];

export default function Faculty() {
  const { user } = useAuth();
  return (
    <CrudPage title="Faculty" subtitle="Instructors and their branch assignments" entity="Faculty" plural="Faculty members" endpoint="/faculty"
      columns={columns} fields={fields} searchPlaceholder="Search by name, email, code or specialization…"
      filters={[{ name: 'branchId', label: 'All branches', source: BRANCHES }]}
      canWrite={canWrite(user.role, 'faculty')} rowName={(r) => r.name}
      details={(r) => [
        { label: 'Employee code', value: r.employeeCode }, { label: 'Name', value: r.name }, { label: 'Email', value: r.email },
        { label: 'Phone', value: r.phone }, { label: 'Specialization', value: r.specialization }, { label: 'Designation', value: r.designation },
        { label: 'Branch', value: r.branchName }, { label: 'Joined', value: fmtDate(r.joinedOn) }, { label: 'Status', value: <Badge value={r.status} /> },
      ]} />
  );
}
