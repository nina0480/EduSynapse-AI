import CrudPage from '../components/CrudPage.jsx';
import { Badge } from '../components/ui.jsx';
import { useAuth } from '../context/AuthContext.jsx';
import { canWrite } from '../utils/permissions.js';
import { fmtDate, pctTone, todayISO } from '../utils/format.js';

const TYPES = ['EXAM', 'QUIZ', 'ASSIGNMENT', 'PROJECT'].map((t) => ({ value: t, label: t.charAt(0) + t.slice(1).toLowerCase() }));
const STUDENTS = { endpoint: '/students', value: 'id', label: (s) => `${s.name} (${s.enrollmentNo})` };
const BRANCHES = { endpoint: '/branches', value: 'id', label: 'name' };

const fields = [
  { name: 'studentId', label: 'Student', type: 'select', required: true, source: STUDENTS, asNumber: true, hint: "The score is linked to the student's current course" },
  { name: 'title', label: 'Title', required: true, maxLength: 150, placeholder: 'e.g. Mid-term Exam' },
  { name: 'assessmentType', label: 'Type', type: 'select', required: true, options: TYPES, default: 'EXAM' },
  { name: 'assessedOn', label: 'Date', type: 'date', required: true, notFuture: true, default: todayISO() },
  { name: 'maxScore', label: 'Maximum score', type: 'number', required: true, min: 0.01, max: 9999, step: '0.01', default: 100 },
  { name: 'score', label: 'Score obtained', type: 'number', required: true, min: 0, max: 9999, step: '0.01' },
];

const validateForm = (v) => (v.score !== '' && v.maxScore !== '' && Number(v.score) > Number(v.maxScore) ? { score: 'Score cannot exceed the maximum score' } : {});

const columns = [
  { key: 'studentName', label: 'Student', render: (r) => <div><div className="font-medium">{r.studentName}</div><div className="font-mono text-xs text-ink-muted">{r.enrollmentNo}</div></div> },
  { key: 'courseName', label: 'Course' },
  { key: 'title', label: 'Assessment', render: (r) => <div><div>{r.title}</div><div className="mt-0.5"><Badge value={r.assessmentType} /></div></div> },
  { key: 'score', label: 'Score', render: (r) => <div><span className="font-medium">{r.score} / {r.maxScore}</span> <span className={`ml-1 text-xs font-semibold ${pctTone(r.percentage)}`}>{r.percentage}%</span></div> },
  { key: 'assessedOn', label: 'Date', render: (r) => fmtDate(r.assessedOn) },
];

export default function Assessments() {
  const { user } = useAuth();
  const filters = [
    ...(user.role === 'ADMIN' ? [{ name: 'branchId', label: 'All branches', source: BRANCHES }] : []),
    { name: 'studentId', label: 'All students', source: STUDENTS },
    { name: 'type', label: 'All types', options: TYPES },
  ];
  return (
    <CrudPage title="Assessments" subtitle="Examination and assessment marks used to monitor academic progress" entity="Assessment" endpoint="/assessments"
      columns={columns} fields={fields} filters={filters} validateForm={validateForm} searchPlaceholder="Search by title, student or enrollment no…"
      canWrite={canWrite(user.role, 'assessments')} rowName={(r) => `${r.title} · ${r.studentName}`}
      details={(r) => [
        { label: 'Student', value: `${r.studentName} (${r.enrollmentNo})` }, { label: 'Branch', value: r.branchName }, { label: 'Course', value: r.courseName },
        { label: 'Title', value: r.title }, { label: 'Type', value: <Badge value={r.assessmentType} /> }, { label: 'Date', value: fmtDate(r.assessedOn) },
        { label: 'Score', value: `${r.score} / ${r.maxScore}` }, { label: 'Percentage', value: <span className={pctTone(r.percentage)}>{r.percentage}%</span> },
      ]} />
  );
}
