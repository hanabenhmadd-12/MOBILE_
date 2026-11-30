// Peuple Firebase (Auth + Firestore) avec des utilisateurs, cours, comptes rendus, notes et messages.
// Usage : node tools/seed/seed.mjs [nbEtudiants=24]
// Chaque écriture est faite avec le jeton de l'utilisateur concerné : les règles Firestore sont donc testées en vrai.
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const here = dirname(fileURLToPath(import.meta.url));
const gs = JSON.parse(readFileSync(join(here, '../../app/google-services.json'), 'utf8'));
const PROJECT = gs.project_info.project_id;
const KEY = gs.client[0].api_key[0].current_key;
const PASSWORD = 'Demo1234!';
const NB_ETUDIANTS = Number(process.argv[2] ?? 24);
const FS = `https://firestore.googleapis.com/v1/projects/${PROJECT}/databases/(default)/documents`;

const FILIERES = ['LSI1', 'LSI2', 'LSI3', 'LFIG1', 'LFIG2', 'LFIG3'];
const MATIERES = ['Développement Mobile', 'Analyse de Données', 'Sécurité Informatique',
  'Apprentissage Automatique', 'Réseaux', 'Génie Logiciel'];
const PRENOMS = ['Mohamed', 'Sarra', 'Yassine', 'Amira', 'Karim', 'Ines', 'Walid', 'Rania', 'Omar', 'Lina',
  'Hatem', 'Nour', 'Bilel', 'Syrine', 'Aymen', 'Mariem', 'Fares', 'Yosra', 'Anis', 'Dorra', 'Skander', 'Emna', 'Hedi', 'Salma'];
const NOMS = ['Ben Ali', 'Trabelsi', 'Gharbi', 'Jebali', 'Mansouri', 'Hamdi', 'Khelifi', 'Bouzid', 'Chaabane', 'Dridi'];
const ENSEIGNANTS = [
  { nom: 'Prof. Slim Amor', email: 'slim.amor@uniconnect.test', filieres: ['LSI1', 'LSI2', 'LSI3'], matieres: ['Développement Mobile', 'Génie Logiciel'] },
  { nom: 'Prof. Hela Mrad', email: 'hela.mrad@uniconnect.test', filieres: ['LSI1', 'LFIG1', 'LFIG2'], matieres: ['Analyse de Données', 'Apprentissage Automatique'] },
  { nom: 'Prof. Nabil Zouari', email: 'nabil.zouari@uniconnect.test', filieres: ['LSI2', 'LSI3', 'LFIG3'], matieres: ['Sécurité Informatique', 'Réseaux'] },
];

// ---------- helpers REST ----------
const enc = (v) => {
  if (v === null || v === undefined) return { nullValue: null };
  if (typeof v === 'string') return { stringValue: v };
  if (typeof v === 'boolean') return { booleanValue: v };
  if (typeof v === 'number') return Number.isInteger(v) ? { integerValue: String(v) } : { doubleValue: v };
  if (Array.isArray(v)) return { arrayValue: { values: v.map(enc) } };
  return { mapValue: { fields: Object.fromEntries(Object.entries(v).map(([k, x]) => [k, enc(x)])) } };
};
const fields = (o) => Object.fromEntries(Object.entries(o).map(([k, v]) => [k, enc(v)]));

async function auth(email, nom) {
  const call = (op, extra = {}) => fetch(`https://identitytoolkit.googleapis.com/v1/accounts:${op}?key=${KEY}`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password: PASSWORD, returnSecureToken: true, ...extra }),
  }).then((r) => r.json());
  let r = await call('signUp');
  if (r.error?.message === 'EMAIL_EXISTS') r = await call('signInWithPassword');
  if (r.error) throw new Error(`Auth ${email}: ${r.error.message}`);
  return { uid: r.localId, token: r.idToken, email, nom };
}

const stats = { created: 0, skipped: 0, failed: 0 };
// PATCH sur un id précis => idempotent. mask : liste de champs à mettre à jour (mise à jour partielle)
async function put(user, col, id, data, mask) {
  const q = mask ? '?' + mask.map((m) => `updateMask.fieldPaths=${m}`).join('&') : '';
  const r = await fetch(`${FS}/${col}/${id}${q}`, {
    method: 'PATCH', headers: { Authorization: `Bearer ${user.token}`, 'Content-Type': 'application/json' },
    body: JSON.stringify({ fields: fields(data) }),
  });
  if (r.ok) { stats.created++; return true; }
  const e = await r.json();
  if (r.status === 403) { stats.skipped++; return false; } // déjà existant (règles : pas de ré-écriture)
  stats.failed++; console.error(`  ! ${col}/${id}: ${e.error?.message}`);
  return false;
}

let seed = 42; const rand = () => (seed = (seed * 16807) % 2147483647) / 2147483647; // reproductible
const pick = (a) => a[Math.floor(rand() * a.length)];
const DAY = 86400000, now = Date.now();
const PDF = 'https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf';

// ---------- déroulé ----------
console.log(`Projet ${PROJECT} — ${ENSEIGNANTS.length} enseignants, ${NB_ETUDIANTS} étudiants`);

console.log('1/5 Comptes enseignants…');
const profs = [];
for (const p of ENSEIGNANTS) {
  const u = await auth(p.email, p.nom);
  await put(u, 'users', u.uid, { uid: u.uid, nom: p.nom, email: p.email, role: 'enseignant', filieres: p.filieres, matieres: p.matieres });
  for (const m of p.matieres) await put(u, 'matieres', m, { nom: m, date: now });
  profs.push({ ...u, ...p });
}

console.log('2/5 Comptes étudiants…');
const etus = [];
for (let i = 0; i < NB_ETUDIANTS; i++) {
  const nom = `${PRENOMS[i % PRENOMS.length]} ${NOMS[(i * 7) % NOMS.length]}`;
  const email = `etudiant${String(i + 1).padStart(2, '0')}@uniconnect.test`;
  const filiere = FILIERES[i % FILIERES.length];
  const u = await auth(email, nom);
  await put(u, 'users', u.uid, { uid: u.uid, nom, email, role: 'etudiant', filiere });
  etus.push({ ...u, filiere });
}

console.log('3/5 Cours et TP…');
const docs = [];
for (const p of profs) {
  for (const filiere of p.filieres) for (const matiere of p.matieres) for (const [type, n] of [['Cours', 1], ['TP', 2]]) for (let k = 1; k <= n; k++) {
    const id = `doc_${p.uid.slice(0, 6)}_${filiere}_${matiere.slice(0, 4)}_${type}${k}`.replace(/\s/g, '');
    const titre = type === 'Cours' ? `Cours — ${matiere} (${filiere})` : `TP ${k} — ${matiere} (${filiere})`;
    const d = { id, titre, type, matiere, filiere, url: PDF, idEnseignant: p.uid, nomEnseignant: p.nom,
      date: now - Math.floor(rand() * 30) * DAY, description: `Support de ${type.toLowerCase()} de ${matiere} pour la filière ${filiere}.`,
      dateLimite: type === 'TP' ? new Date(now + (7 + k * 7) * DAY).toISOString().slice(0, 10) : '' };
    await put(p, 'documents', id, d);
    docs.push({ ...d, prof: p });
  }
}

console.log('4/5 Comptes rendus et notes…');
const COMMENTS = ['Très bon travail, rigoureux.', 'Correct, mais manque de détails dans l\'analyse.', 'Excellent rendu, bravo !',
  'Rapport incomplet : pensez à justifier vos choix.', 'Bonne démarche, quelques erreurs de conception.'];
let nbCR = 0;
for (const e of etus) {
  const mesTP = docs.filter((d) => d.type === 'TP' && d.filiere === e.filiere);
  for (const d of mesTP) {
    if (rand() < 0.35) continue; // tous les étudiants ne rendent pas tous les TP
    const id = `cr_${e.uid.slice(0, 8)}_${d.id}`.slice(0, 120);
    const date = now - Math.floor(rand() * 20) * DAY;
    const ok = await put(e, 'comptesRendus', id, { id, idEtudiant: e.uid, nomEtudiant: e.nom, idDocument: d.id, titreDocument: d.titre,
      url: PDF, date, note: -1.0, commentaire: '', statut: 'EN_ATTENTE', dateNotation: 0,
      descriptionEtudiant: 'Compte rendu complet avec captures et conclusion.', matiere: d.matiere, filiere: d.filiere });
    nbCR++;
    if (ok && rand() < 0.65) { // 65 % sont corrigés par l'enseignant
      const note = Math.round((6 + rand() * 14) * 2) / 2;
      await put(d.prof, 'comptesRendus', id, { note, commentaire: pick(COMMENTS), statut: 'NOTE', dateNotation: date + DAY },
        ['note', 'commentaire', 'statut', 'dateNotation']);
    }
  }
  // note finale par matière enseignée dans la filière
  for (const p of profs.filter((p) => p.filieres.includes(e.filiere))) for (const matiere of p.matieres) {
    const id = `note_${e.uid.slice(0, 8)}_${matiere.replace(/\s/g, '').slice(0, 8)}`;
    await put(p, 'notes', id, { id, idEtudiant: e.uid, nomEtudiant: e.nom, matiere, filiere: e.filiere,
      valeur: Math.round((7 + rand() * 13) * 4) / 4, idEnseignant: p.uid, date: now - Math.floor(rand() * 10) * DAY });
  }
}

console.log('5/5 Messages…');
let nbMsg = 0;
for (const e of etus.slice(0, Math.min(etus.length, 12))) {
  const p = profs.find((p) => p.filieres.includes(e.filiere)); if (!p) continue;
  const conv = [[e, p, 'Bonjour Professeur, puis-je avoir un délai supplémentaire pour le TP ?'],
    [p, e, `Bonjour ${e.nom.split(' ')[0]}, oui, vous avez jusqu'à vendredi.`], [e, p, 'Merci beaucoup !']];
  for (let i = 0; i < conv.length; i++) {
    const [from, to, texte] = conv[i];
    const id = `msg_${e.uid.slice(0, 6)}_${p.uid.slice(0, 6)}_${i}`;
    await put(from, 'messages', id, { id, idExpediteur: from.uid, nomExpediteur: from.nom, idDestinataire: to.uid, nomDestinataire: to.nom,
      texte, date: now - (conv.length - i) * 3600000 }); nbMsg++;
  }
}

console.log(`\nTerminé — écrits: ${stats.created}, déjà présents: ${stats.skipped}, erreurs: ${stats.failed}`);
console.log(`Comptes rendus ciblés: ${nbCR}, messages: ${nbMsg}`);
console.log(`Connexion de test : slim.amor@uniconnect.test / etudiant01@uniconnect.test  — mot de passe ${PASSWORD}`);
process.exit(stats.failed ? 1 : 0);
