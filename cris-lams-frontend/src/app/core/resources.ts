/**
 * One entry per backend module that follows the same list / add / edit / delete
 * pattern. The generic ResourcePage screen builds its table and form from these.
 *
 * Field keys match the entity fields in the backend. Fields typed 'asset' are
 * sent as `landAssetId`. Fields with `suggestions` accept any text, because the
 * accepted status and category values are decided by your backend.
 *
 * If a module does not support editing or deleting yet, set `canUpdate` or
 * `canDelete` to false and the matching buttons disappear.
 */
export type FieldType = 'text' | 'number' | 'date' | 'textarea' | 'asset';

export interface Field {
  key: string;
  label: string;
  type?: FieldType;
  required?: boolean;
  /** Show as a column in the table. */
  column?: boolean;
  /** Span both columns in the form. */
  full?: boolean;
  /** Key of the field that holds this number's unit, shown after the value. */
  unitKey?: string;
  money?: boolean;
  suggestions?: string[];
  hint?: string;
}

export interface Resource {
  key: string;
  title: string;
  singular: string;
  path: string;
  icon: string;
  blurb: string;
  /** Field that names a record in confirmations, such as the case number. */
  titleField: string;
  statusKey?: string;
  fields: Field[];
  canUpdate: boolean;
  canDelete: boolean;
}

const AREA_UNITS = ['HECTARE', 'ACRE', 'SQ_METER', 'SQ_FEET'];

export const RESOURCES: Record<string, Resource> = {
  'land-assets': {
    key: 'land-assets',
    title: 'Land assets',
    singular: 'land asset',
    path: 'land-assets',
    icon: 'land',
    blurb: 'The register of railway land. Every other record links back to an asset.',
    titleField: 'assetCode',
    statusKey: 'status',
    canUpdate: true,
    canDelete: true,
    fields: [
      { key: 'assetCode', label: 'Asset code', required: true, column: true },
      { key: 'plotNumber', label: 'Plot number', column: true },
      { key: 'zone', label: 'Zone' },
      { key: 'division', label: 'Division', column: true },
      { key: 'station', label: 'Station', column: true },
      { key: 'khasraNumber', label: 'Khasra number' },
      { key: 'surveyNumber', label: 'Survey number' },
      { key: 'state', label: 'State' },
      { key: 'district', label: 'District' },
      { key: 'village', label: 'Village' },
      { key: 'area', label: 'Area', type: 'number', required: true, column: true, unitKey: 'areaUnit' },
      { key: 'areaUnit', label: 'Area unit', suggestions: AREA_UNITS },
      { key: 'ownershipType', label: 'Ownership type', suggestions: ['RAILWAY', 'LEASED', 'STATE_GOVT', 'PRIVATE'] },
      { key: 'acquisitionDate', label: 'Acquisition date', type: 'date' },
      { key: 'landCategory', label: 'Land category' },
      { key: 'landUse', label: 'Land use' },
      { key: 'status', label: 'Status', column: true, suggestions: ['ACTIVE', 'ENCROACHED', 'VACANT', 'IN_DISPUTE'] },
      { key: 'remarks', label: 'Remarks', type: 'textarea', full: true },
    ],
  },

  encroachments: {
    key: 'encroachments',
    title: 'Encroachments',
    singular: 'encroachment case',
    path: 'encroachments',
    icon: 'alert',
    blurb: 'Unauthorised occupation of railway land, from detection through notice and legal action.',
    titleField: 'caseNumber',
    statusKey: 'status',
    canUpdate: true,
    canDelete: true,
    fields: [
      { key: 'caseNumber', label: 'Case number', required: true, column: true },
      { key: 'landAssetId', label: 'Land asset', type: 'asset', required: true, column: true, full: true },
      { key: 'encroacherName', label: 'Encroacher name', required: true, column: true },
      { key: 'encroacherType', label: 'Encroacher type', suggestions: ['INDIVIDUAL', 'COMMERCIAL', 'RESIDENTIAL', 'RELIGIOUS', 'INSTITUTION'] },
      { key: 'detectionDate', label: 'Detected on', type: 'date', column: true },
      { key: 'occupiedArea', label: 'Occupied area', type: 'number', column: true, unitKey: 'areaUnit' },
      { key: 'areaUnit', label: 'Area unit', suggestions: AREA_UNITS },
      { key: 'locationDetails', label: 'Location details', full: true },
      { key: 'description', label: 'Description', type: 'textarea', full: true },
      { key: 'noticeReference', label: 'Notice reference' },
      { key: 'noticeDate', label: 'Notice date', type: 'date' },
      { key: 'legalCaseReference', label: 'Legal case reference' },
      { key: 'status', label: 'Status', column: true, suggestions: ['DETECTED', 'NOTICE_ISSUED', 'UNDER_LITIGATION', 'EVICTED', 'REGULARISED'] },
      { key: 'remarks', label: 'Remarks', type: 'textarea', full: true },
    ],
  },

  wayleaves: {
    key: 'wayleaves',
    title: 'Wayleaves',
    singular: 'wayleave',
    path: 'wayleaves',
    icon: 'link',
    blurb: 'Permissions for pipelines, cables, power lines and road crossings over railway land.',
    titleField: 'wayleaveNumber',
    statusKey: 'status',
    canUpdate: true,
    canDelete: true,
    fields: [
      { key: 'wayleaveNumber', label: 'Wayleave number', required: true, column: true, hint: 'Cannot be changed after the wayleave is created.' },
      { key: 'landAssetId', label: 'Land asset', type: 'asset', required: true, column: true, full: true },
      { key: 'applicantName', label: 'Applicant name', required: true, column: true },
      { key: 'applicantType', label: 'Applicant type', suggestions: ['GOVERNMENT', 'PSU', 'PRIVATE_COMPANY', 'UTILITY', 'INDIVIDUAL'] },
      {
        key: 'wayleaveType',
        label: 'Wayleave type',
        required: true,
        column: true,
        suggestions: ['PIPELINE', 'CABLE', 'POWER_LINE', 'ROAD_CROSSING', 'OTHER'],
        hint: 'One of PIPELINE, CABLE, POWER_LINE, ROAD_CROSSING or OTHER.',
      },
      { key: 'purposeDescription', label: 'Purpose', type: 'textarea', full: true },
      { key: 'affectedArea', label: 'Affected area', type: 'number', unitKey: 'areaUnit' },
      { key: 'areaUnit', label: 'Area unit', suggestions: AREA_UNITS },
      { key: 'lengthInMeters', label: 'Length (metres)', type: 'number' },
      { key: 'annualFee', label: 'Annual fee (INR)', type: 'number', money: true },
      { key: 'applicationDate', label: 'Applied on', type: 'date' },
      { key: 'approvalDate', label: 'Approved on', type: 'date' },
      { key: 'startDate', label: 'Starts on', type: 'date' },
      { key: 'expiryDate', label: 'Expires on', type: 'date', column: true },
      {
        key: 'status',
        label: 'Status',
        required: true,
        column: true,
        suggestions: ['APPLIED', 'UNDER_REVIEW', 'APPROVED', 'ACTIVE', 'REJECTED', 'EXPIRED', 'TERMINATED'],
        hint: 'One of APPLIED, UNDER_REVIEW, APPROVED, ACTIVE, REJECTED, EXPIRED or TERMINATED.',
      },
      { key: 'remarks', label: 'Remarks', type: 'textarea', full: true },
    ],
  },

  'vacant-lands': {
    key: 'vacant-lands',
    title: 'Vacant land',
    singular: 'vacant land record',
    path: 'vacant-lands',
    icon: 'vacant',
    blurb: 'Land that is free to use. Each land asset can have one vacant land record.',
    titleField: 'landAssetId',
    statusKey: 'status',
    canUpdate: true,
    canDelete: true,
    fields: [
      { key: 'landAssetId', label: 'Land asset', type: 'asset', required: true, column: true, full: true },
      { key: 'availableArea', label: 'Available area', type: 'number', required: true, column: true, unitKey: 'areaUnit' },
      { key: 'areaUnit', label: 'Area unit', suggestions: AREA_UNITS },
      { key: 'lastInspectionDate', label: 'Last inspected', type: 'date', column: true },
      { key: 'proposedUse', label: 'Proposed use', column: true, suggestions: ['COMMERCIAL', 'PARKING', 'GREEN_BELT', 'STORAGE', 'FUTURE_EXPANSION'] },
      { key: 'status', label: 'Status', column: true, suggestions: ['AVAILABLE', 'ALLOTTED', 'UNDER_REVIEW'] },
      { key: 'remarks', label: 'Remarks', type: 'textarea', full: true },
    ],
  },

  'land-acquisitions': {
    key: 'land-acquisitions',
    title: 'Acquisitions',
    singular: 'acquisition case',
    path: 'land-acquisitions',
    icon: 'flag',
    blurb: 'Land being acquired for projects, from proposal and approval to possession.',
    titleField: 'caseNumber',
    statusKey: 'status',
    canUpdate: true,
    canDelete: true,
    fields: [
      { key: 'caseNumber', label: 'Case number', required: true, column: true },
      { key: 'projectName', label: 'Project name', required: true, column: true },
      { key: 'state', label: 'State' },
      { key: 'district', label: 'District' },
      { key: 'village', label: 'Village' },
      { key: 'khasraNumber', label: 'Khasra number' },
      { key: 'landOwnerName', label: 'Landowner name' },
      { key: 'acquisitionType', label: 'Acquisition type', suggestions: ['PERMANENT', 'TEMPORARY', 'LEASE'] },
      { key: 'proposedArea', label: 'Proposed area', type: 'number', column: true, unitKey: 'areaUnit' },
      { key: 'areaUnit', label: 'Area unit', suggestions: AREA_UNITS },
      { key: 'estimatedCost', label: 'Estimated cost (INR)', type: 'number', money: true },
      { key: 'approvedCost', label: 'Approved cost (INR)', type: 'number', money: true, column: true },
      { key: 'proposalDate', label: 'Proposal date', type: 'date', column: true },
      { key: 'approvalDate', label: 'Approval date', type: 'date' },
      { key: 'possessionDate', label: 'Possession date', type: 'date' },
      { key: 'status', label: 'Status', column: true, suggestions: ['PROPOSED', 'UNDER_REVIEW', 'APPROVED', 'POSSESSION_TAKEN', 'REJECTED'] },
      { key: 'remarks', label: 'Remarks', type: 'textarea', full: true },
    ],
  },
};
