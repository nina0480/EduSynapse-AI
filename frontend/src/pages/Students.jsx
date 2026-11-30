import CrudPage from '../components/CrudPage.jsx';
import { Badge } from '../components/ui.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { canWrite } from '../utils/permissions.js';
import { fmtDate } from '../utils/format.js';

const PHONE = /^[0-9+\-\s()]{7,20}$/;
const STATUS = [{ value: 'ACTIVE', label: 'Active' }, { value: 'INACTIVE', label: 'Inactive' }, { value: 'GRADUATED', label: 'Graduated' }];
const GENDER = ['Male', 'Female', 'Other'].map((g) => ({ value: g, label: g }));
const BRANCHES = { endpoint: '/branches', value: 'id', label: 'name' };
const COURSES = { endpoint: '/courses', value: 'id', label: (c) => `${c.code} · ${c.name}` };

const fields = [
  { name: 'enrollmentNo', label: 'Enrollment no.', required: true, maxLength: 30, placeholder: 'e.g. STU260041' },
  { name: 'name', label: 'Full name', required: true, maxLength: 100 },
  { name: 'email', label: 'Email', type: 'email', required: true },
  { name: 'phone', label: 'Phone', pattern: PHONE, patternMessage: 'Enter a valid phone number' },
  { name: 'dateOfBirth', label: 'Date of birth', type: 'date', past: true },
  { name: 'gender', label: 'Gender', type: 'select', options: GENDER },
  { name: 'branchId', label: 'Branch', type: 'select', required: true, source: BRANCHES, asNumber: true },
  { name: 'courseId', label: 'Course', type: 'select', source: COURSES, asNumber: true, hint: 'Changing the course drops the previous active enrollment' },
  { name: 'guardianName', label: 'Guardian name', maxLength: 100 },
  { name: 'guardianPhone', label: 'Guardian phone', pattern: PHONE, patternMessage: 'Enter a valid phone number' },
  { name: 'guardianEmail', label: 'Guardian email', type: 'email', hint: 'Absence notices are e-mailed here automatically' },
  { name: 'admissionDate', label: 'Admission date', type: 'date' },
  { name: 'status', label: 'Status', type: 'select', required: true, options: STATUS, default: 'ACTIVE' },
  { name: 'address', label: 'Address', type: 'textarea', maxLength: 255 },
];

const columns = [
  { key: 'enrollmentNo', label: 'Enrollment', render: (r) => <span className="font-mono text-xs text-cyan">{r.enrollmentNo}</span> },
  { key: 'name', label: 'Student', render: (r) => <div><div className="font-medium">{r.name}</div><div className="text-xs text-ink-muted">{r.email}</div></div> },
  { key: 'branchName', label: 'Branch' },
  { key: 'courseName', label: 'Course', render: (r) => r.courseName || <span className="text-ink-muted">Unassigned</span> },
  { key: 'status', label: 'Status', render: (r) => <Badge value={r.status} /> },
];

export default function Students() {
  const { user } = useAuth();
  return (
    <CrudPage title="Students" subtitle="Enrolled students across all branches" entity="Student" endpoint="/students"
      columns={columns} fields={fields} searchPlaceholder="Search by name, email or enrollment no…"
      filters={[
        { name: 'branchId', label: 'All branches', source: BRANCHES },
        { name: 'courseId', label: 'All courses', source: COURSES },
        { name: 'status', label: 'All statuses', options: STATUS },
      ]}
      canWrite={canWrite(user.role, 'students')} rowName={(r) => r.name}
      details={(r) => [
        { label: 'Enrollment no.', value: r.enrollmentNo }, { label: 'Name', value: r.name }, { label: 'Email', value: r.email },
        { label: 'Phone', value: r.phone }, { label: 'Date of birth', value: fmtDate(r.dateOfBirth) }, { label: 'Gender', value: r.gender },
        { label: 'Branch', value: r.branchName }, { label: 'Course', value: r.courseName || 'Unassigned' },
        { label: 'Guardian', value: r.guardianName }, { label: 'Guardian phone', value: r.guardianPhone }, { label: 'Guardian email', value: r.guardianEmail },
        { label: 'Admission date', value: fmtDate(r.admissionDate) }, { label: 'Status', value: <Badge value={r.status} /> },
        { label: 'Address', value: r.address },
      ]} />
  );
}
