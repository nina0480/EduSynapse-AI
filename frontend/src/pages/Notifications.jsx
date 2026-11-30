import CrudPage from '../components/CrudPage.jsx';
import { Badge } from '../components/ui.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { fmtDate, fmtDateTime } from '../utils/format.js';

const STATUS = [['SENT', 'Sent'], ['FAILED', 'Failed'], ['SKIPPED', 'Skipped']].map(([value, label]) => ({ value, label }));
const BRANCHES = { endpoint: '/branches', value: 'id', label: 'name' };

const columns = [
  { key: 'studentName', label: 'Student', render: (r) => <div><div className="font-medium">{r.studentName}</div><div className="font-mono text-xs text-ink-muted">{r.enrollmentNo}</div></div> },
  { key: 'guardianName', label: 'Guardian', render: (r) => <div><div>{r.guardianName || '—'}</div><div className="text-xs text-ink-muted">{r.recipient || 'No email on file'}</div></div> },
  { key: 'attendanceDate', label: 'Absent on', render: (r) => fmtDate(r.attendanceDate) },
  { key: 'status', label: 'Status', render: (r) => <Badge value={r.status} /> },
  { key: 'errorMessage', label: 'Result', render: (r) => (r.status === 'SENT' ? <span className="text-xs text-ink-muted">Sent {fmtDateTime(r.sentAt)}</span> : <span className="text-xs text-ink-muted">{r.errorMessage || '—'}</span>) },
];

/** Read-only log of the absence e-mails sent to parents. E-mails are sent automatically when attendance is saved with an "Absent" mark. */
export default function Notifications() {
  const { user } = useAuth();
  const filters = [...(user.role === 'ADMIN' ? [{ name: 'branchId', label: 'All branches', source: BRANCHES }] : []), { name: 'status', label: 'All statuses', options: STATUS }];
  return (
    <CrudPage title="Parent Notifications" subtitle="Absence e-mails sent automatically to parents and guardians" entity="Notification" endpoint="/notifications"
      columns={columns} fields={[]} filters={filters} searchPlaceholder="Search by student, enrollment no or e-mail…"
      canWrite={false} rowName={(r) => r.studentName}
      details={(r) => [
        { label: 'Student', value: `${r.studentName} (${r.enrollmentNo})` }, { label: 'Branch', value: r.branchName },
        { label: 'Guardian', value: r.guardianName }, { label: 'Sent to', value: r.recipient }, { label: 'Absent on', value: fmtDate(r.attendanceDate) },
        { label: 'Status', value: <Badge value={r.status} /> }, { label: 'Sent at', value: r.sentAt ? fmtDateTime(r.sentAt) : '—' },
        { label: 'Result', value: r.errorMessage || (r.status === 'SENT' ? 'Delivered to the mail server' : '—') },
      ]} />
  );
}
