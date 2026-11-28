import CrudPage from '../components/CrudPage.jsx';
import { Badge } from '../components/ui.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { canWrite } from '../utils/permissions.js';

const TYPES = [['CLASSROOM', 'Classroom'], ['LAB', 'Lab'], ['PROJECTOR', 'Projector'], ['COMPUTER', 'Computer'], ['OTHER', 'Other']].map(([value, label]) => ({ value, label }));
const STATUS = [['AVAILABLE', 'Available'], ['MAINTENANCE', 'Maintenance'], ['RETIRED', 'Retired']].map(([value, label]) => ({ value, label }));
const BRANCHES = { endpoint: '/branches', value: 'id', label: 'name' };

const fields = [
  { name: 'branchId', label: 'Branch', type: 'select', required: true, source: BRANCHES, asNumber: true },
  { name: 'resourceType', label: 'Type', type: 'select', required: true, options: TYPES },
  { name: 'name', label: 'Name', required: true, maxLength: 120, placeholder: 'e.g. Computer Lab' },
  { name: 'status', label: 'Status', type: 'select', required: true, options: STATUS, default: 'AVAILABLE' },
  { name: 'quantity', label: 'Total quantity', type: 'number', required: true, min: 0, max: 100000, default: 1 },
  { name: 'availableQuantity', label: 'Currently available', type: 'number', required: true, min: 0, max: 100000, default: 1 },
];

const validateForm = (v) => (v.quantity !== '' && v.availableQuantity !== '' && Number(v.availableQuantity) > Number(v.quantity) ? { availableQuantity: 'Available cannot exceed total quantity' } : {});

const columns = [
  { key: 'branchName', label: 'Branch' },
  { key: 'name', label: 'Resource', render: (r) => <div><div className="font-medium">{r.name}</div><div className="mt-0.5"><Badge value={r.resourceType} /></div></div> },
  { key: 'availableQuantity', label: 'Available', render: (r) => `${r.availableQuantity} / ${r.quantity}` },
  { key: 'utilizationPercent', label: 'In use', render: (r) => (
    <div className="flex items-center gap-2"><div className="h-2 w-20 overflow-hidden rounded-full bg-navy-raised"><div className={`h-full ${r.utilizationPercent >= 80 ? 'bg-rose-500' : r.utilizationPercent >= 50 ? 'bg-amber-500' : 'bg-emerald-500'}`} style={{ width: `${r.utilizationPercent}%` }} /></div><span className="text-xs">{r.utilizationPercent}%</span></div>) },
  { key: 'status', label: 'Status', render: (r) => <Badge value={r.status} /> },
];

export default function Resources() {
  const { user } = useAuth();
  const filters = [...(user.role === 'ADMIN' ? [{ name: 'branchId', label: 'All branches', source: BRANCHES }] : []), { name: 'type', label: 'All types', options: TYPES }];
  return (
    <CrudPage title="Resources" subtitle="Classrooms, labs and equipment available at each branch" entity="Resource" endpoint="/resources"
      columns={columns} fields={fields} filters={filters} validateForm={validateForm} searchPlaceholder="Search resources…"
      canWrite={canWrite(user.role, 'resources')} rowName={(r) => `${r.name} (${r.branchName})`}
      details={(r) => [
        { label: 'Branch', value: r.branchName }, { label: 'Name', value: r.name }, { label: 'Type', value: <Badge value={r.resourceType} /> },
        { label: 'Status', value: <Badge value={r.status} /> }, { label: 'Total quantity', value: r.quantity }, { label: 'Available', value: r.availableQuantity },
        { label: 'In use', value: `${r.utilizationPercent}%` },
      ]} />
  );
}
