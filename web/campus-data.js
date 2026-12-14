/**
 * OffTrack - Chitkara University campus graph data (locations & road segments)
 */

// Approximate demo pins around Chitkara University's published campus location.
const CAMPUS_LOCATIONS = [
  { id: 'A', name: 'Main Gate', type: 'GATE', isMedicalCentre: false, lat: 30.51450, lng: 76.65960 },
  { id: 'B', name: 'Pie Girls Hostel', type: 'HOSTEL', isMedicalCentre: false, lat: 30.51472, lng: 76.66218 },
  { id: 'C', name: 'Le Corbusier Block', type: 'BUILDING', isMedicalCentre: false, lat: 30.51728, lng: 76.66053 },
  { id: 'D', name: 'Library', type: 'BUILDING', isMedicalCentre: false, lat: 30.51770, lng: 76.66010 },
  { id: 'E', name: 'Turing Block', type: 'BUILDING', isMedicalCentre: false, lat: 30.51625, lng: 76.66050 },
  { id: 'F', name: 'Neelam Hospital', type: 'MEDICAL_CENTRE', isMedicalCentre: true, lat: 30.51780, lng: 76.65734 },
  { id: 'G', name: 'Martin Luther Block', type: 'BUILDING', isMedicalCentre: false, lat: 30.51395, lng: 76.66043 },
  { id: 'H', name: 'Rockefeller Block', type: 'BUILDING', isMedicalCentre: false, lat: 30.51395, lng: 76.65982 },
  { id: 'I', name: 'Newton Block', type: 'BUILDING', isMedicalCentre: false, lat: 30.51644, lng: 76.65921 },
  { id: 'J', name: 'De Morgan Block', type: 'BUILDING', isMedicalCentre: false, lat: 30.51568, lng: 76.65951 },
  { id: 'K', name: 'Einstein Hall (Galileo Block)', type: 'BUILDING', isMedicalCentre: false, lat: 30.51584, lng: 76.66116 },
  { id: 'L', name: 'Pythagoras Block', type: 'BUILDING', isMedicalCentre: false, lat: 30.51507, lng: 76.65909 },
  { id: 'M', name: 'Galileo Block', type: 'BUILDING', isMedicalCentre: false, lat: 30.51580, lng: 76.66109 },
  { id: 'N', name: 'Park', type: 'PARK', isMedicalCentre: false, lat: 30.51725, lng: 76.65953 },
  { id: 'O', name: 'Hall', type: 'HALL', isMedicalCentre: false, lat: 30.51535, lng: 76.65941 },
  { id: 'P', name: 'Square 1 Food Court', type: 'FOOD_COURT', isMedicalCentre: false, lat: 30.51492, lng: 76.65981 },
  { id: 'Q', name: 'Boys Hostel', type: 'HOSTEL', isMedicalCentre: false, lat: 30.51365, lng: 76.66163 },
  { id: 'R', name: 'Exploratorium', type: 'FACILITY', isMedicalCentre: false, lat: 30.51580, lng: 76.65714 },
  { id: 'S', name: 'Sportorium', type: 'FACILITY', isMedicalCentre: false, lat: 30.51577, lng: 76.65811 },
  { id: 'T', name: 'Football Ground', type: 'FACILITY', isMedicalCentre: false, lat: 30.51668, lng: 76.65800 },
  { id: 'U', name: 'Volleyball Court', type: 'FACILITY', isMedicalCentre: false, lat: 30.51610, lng: 76.65866 },
  { id: 'V', name: 'Edison Block', type: 'BUILDING', isMedicalCentre: false, lat: 30.51645, lng: 76.66000 },
  { id: 'W', name: 'Fleming Block', type: 'BUILDING', isMedicalCentre: false, lat: 30.51570, lng: 76.66065 },
  { id: 'X', name: 'Admissions Block', type: 'BUILDING', isMedicalCentre: false, lat: 30.51773, lng: 76.65898 },
  { id: 'Y', name: 'T-point', type: 'JUNCTION', isMedicalCentre: false, lat: 30.51457, lng: 76.66045 }
];

const CAMPUS_ROADS = [
  { id: 'R1', from: 'A', to: 'H', blocked: false },
  { id: 'R2', from: 'H', to: 'G', blocked: false },
  { id: 'R3', from: 'G', to: 'Q', blocked: false },
  { id: 'R6', from: 'M', to: 'K', blocked: false },
  { id: 'R7', from: 'K', to: 'E', blocked: false },
  { id: 'R8', from: 'E', to: 'D', blocked: false },
  { id: 'R9', from: 'D', to: 'F', blocked: false },
  { id: 'R10', from: 'D', to: 'N', blocked: false },
  { id: 'R11', from: 'N', to: 'I', blocked: false },
  { id: 'R12', from: 'I', to: 'J', blocked: false },
  { id: 'R13', from: 'J', to: 'O', blocked: false },
  { id: 'R14', from: 'O', to: 'P', blocked: false },
  { id: 'R15', from: 'P', to: 'L', blocked: false },
  { id: 'R16', from: 'L', to: 'A', blocked: false },
  { id: 'R17', from: 'D', to: 'C', blocked: false },
  { id: 'R18', from: 'C', to: 'X', blocked: false },
  { id: 'R19', from: 'E', to: 'V', blocked: false },
  { id: 'R20', from: 'E', to: 'W', blocked: false },
  { id: 'R21', from: 'L', to: 'U', blocked: false },
  { id: 'R22', from: 'U', to: 'T', blocked: false },
  { id: 'R23', from: 'T', to: 'S', blocked: false },
  { id: 'R24', from: 'S', to: 'R', blocked: false },
  { id: 'R25', from: 'C', to: 'E', blocked: false },
  { id: 'R26', from: 'V', to: 'I', blocked: false },
  { id: 'R27', from: 'B', to: 'Y', blocked: false },
  { id: 'R28', from: 'Y', to: 'G', blocked: false },
  { id: 'R29', from: 'Y', to: 'P', blocked: false },
  { id: 'R30', from: 'C', to: 'L', blocked: false }
];

