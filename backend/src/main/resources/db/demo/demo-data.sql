-- Fictional records for demonstrations. Dates follow the day of loading.
-- The password hash '!' matches no password. DemoDataLoader then gives one to three accounts.

INSERT INTO users (first_name, last_name, email, password_hash, enabled) VALUES
    ('Leïla', 'Mansour', 'leila.mansour@iit.test', '!', true),
    ('Karim', 'Belhadj', 'karim.belhadj@iit.test', '!', true),
    ('Sonia', 'Trabelsi', 'sonia.trabelsi@iit.test', '!', true),
    ('Nadia', 'Ferchichi', 'nadia.ferchichi@iit.test', '!', true),
    ('Yasmine', 'Gharbi', 'yasmine.gharbi@etudiant.test', '!', true),
    ('Omar', 'Jaziri', 'omar.jaziri@etudiant.test', '!', true),
    ('Inès', 'Chaabane', 'ines.chaabane@etudiant.test', '!', true),
    ('Mehdi', 'Louati', 'mehdi.louati@etudiant.test', '!', true),
    ('Rania', 'Khelifi', 'rania.khelifi@etudiant.test', '!', true),
    ('Amine', 'Dridi', 'amine.dridi@etudiant.test', '!', true),
    ('Sarra', 'Mejri', 'sarra.mejri@etudiant.test', '!', true),
    ('Walid', 'Ayari', 'walid.ayari@etudiant.test', '!', true);

INSERT INTO administrators (id) SELECT id FROM users WHERE email = 'nadia.ferchichi@iit.test';

INSERT INTO teachers (id, department)
SELECT u.id, v.department
FROM (VALUES
    ('leila.mansour@iit.test', 'Génie logiciel'),
    ('karim.belhadj@iit.test', 'Réseaux et systèmes'),
    ('sonia.trabelsi@iit.test', 'Science des données')
) AS v (email, department) JOIN users u ON u.email = v.email;

INSERT INTO students (id, student_number, program)
SELECT u.id, v.student_number, v.program
FROM (VALUES
    ('yasmine.gharbi@etudiant.test', 'GL-2401', 'Génie logiciel'),
    ('omar.jaziri@etudiant.test', 'GL-2407', 'Génie logiciel'),
    ('ines.chaabane@etudiant.test', 'SD-2403', 'Science des données'),
    ('mehdi.louati@etudiant.test', 'RS-2412', 'Réseaux et systèmes'),
    ('rania.khelifi@etudiant.test', 'GL-2415', 'Génie logiciel'),
    ('amine.dridi@etudiant.test', 'SD-2409', 'Science des données'),
    ('sarra.mejri@etudiant.test', 'GL-2318', 'Génie logiciel'),
    ('walid.ayari@etudiant.test', 'RS-2420', 'Réseaux et systèmes')
) AS v (email, student_number, program) JOIN users u ON u.email = v.email;

INSERT INTO companies (name, sector, address, contact_name, contact_email, contact_phone) VALUES
    ('Atelier Numérix', 'Édition de logiciels', '12 rue des Jasmins, Sfax', 'Hatem Rekik', 'contact@numerix.test', '+216 00 000 001'),
    ('Littoral Logistique', 'Transport et logistique', '4 avenue du Port, Sousse', 'Salma Ben Romdhane', 'rh@littoral.test', '+216 00 000 002'),
    ('Clinique des Oliviers', 'Santé', '30 route de Tunis, Sfax', 'Anis Zouari', 'stages@oliviers.test', '+216 00 000 003'),
    ('Solenvie Énergie', 'Énergie solaire', '7 rue de la Source, Gabès', 'Mouna Hamdi', 'equipe@solenvie.test', '+216 00 000 004');

INSERT INTO internships (student_id, company_id, supervisor_id, title, description, start_date, end_date, status)
SELECT s.id, c.id, t.id, v.title, v.description, current_date + v.starts, current_date + v.ends, v.status
FROM (VALUES
    ('GL-2401', 'Atelier Numérix', 'leila.mansour@iit.test', 'Portail de réservation en ligne',
        'Concevoir et développer un portail qui permet aux clients de réserver un créneau et à l''équipe de gérer son planning.', -56, 64, 'IN_PROGRESS'),
    ('GL-2407', 'Littoral Logistique', 'leila.mansour@iit.test', 'Suivi des livraisons sur mobile',
        'Développer une application mobile de suivi des tournées et de preuve de livraison.', -70, 50, 'IN_PROGRESS'),
    ('SD-2403', 'Clinique des Oliviers', 'sonia.trabelsi@iit.test', 'Prévision de l''occupation des lits',
        'Étudier l''historique d''occupation et proposer un modèle de prévision à sept jours.', -42, 78, 'IN_PROGRESS'),
    ('RS-2412', 'Solenvie Énergie', 'karim.belhadj@iit.test', 'Supervision du réseau des sites solaires',
        'Mettre en place la supervision du réseau et les alertes de panne.', -35, 85, 'IN_PROGRESS'),
    ('GL-2415', 'Atelier Numérix', 'leila.mansour@iit.test', 'Automatisation des tests d''une API',
        'Écrire les tests automatiques et les intégrer à la chaîne de livraison.', 21, 140, 'PLANNED'),
    ('SD-2409', 'Littoral Logistique', NULL, 'Optimisation des tournées de livraison',
        'Comparer des méthodes d''optimisation sur les tournées réelles.', 14, 134, 'PLANNED'),
    ('GL-2318', 'Clinique des Oliviers', 'leila.mansour@iit.test', 'Refonte de la prise de rendez-vous',
        'Moderniser le module de prise de rendez-vous.', -240, -120, 'COMPLETED'),
    ('RS-2420', 'Solenvie Énergie', 'karim.belhadj@iit.test', 'Migration de la messagerie interne',
        'Préparer et exécuter la migration de la messagerie.', -90, 30, 'CANCELLED')
) AS v (student_number, company, supervisor, title, description, starts, ends, status)
JOIN students s ON s.student_number = v.student_number
JOIN companies c ON c.name = v.company
LEFT JOIN users t ON t.email = v.supervisor;

INSERT INTO progress_steps (internship_id, position, title, due_date, completion_percent, progress_comment, validated_at)
SELECT i.id, v.position, v.title, i.start_date + v.due, v.percent, v.comment,
    CASE WHEN v.validated IS NULL THEN NULL ELSE i.start_date + v.validated + time '10:00' END
FROM (VALUES
    ('GL-2401', 1, 'Cahier des charges', 14, 100, 'Besoins validés avec l''entreprise.', 15),
    ('GL-2401', 2, 'Conception', 35, 100, 'Diagrammes et maquettes terminés.', 36),
    ('GL-2401', 3, 'Développement', 85, 60, 'Réservation terminée, planning de l''équipe en cours.', NULL),
    ('GL-2401', 4, 'Tests et recette', 105, 0, NULL, NULL),
    ('GL-2401', 5, 'Rapport final', 118, 0, NULL, NULL),
    ('GL-2407', 1, 'Cahier des charges', 14, 100, 'Remis et relu.', 16),
    ('GL-2407', 2, 'Conception', 60, 100, 'Prête pour validation.', NULL),
    ('GL-2407', 3, 'Développement', 90, 25, 'Écran des tournées commencé.', NULL),
    ('GL-2407', 4, 'Rapport final', 118, 0, NULL, NULL),
    ('SD-2403', 1, 'Étude des données', 21, 100, 'Données nettoyées et décrites.', 22),
    ('SD-2403', 2, 'Modèle de référence', 38, 70, 'Résultats à confirmer sur l''été.', NULL),
    ('SD-2403', 3, 'Modèle final', 90, 0, NULL, NULL),
    ('SD-2403', 4, 'Rapport final', 115, 0, NULL, NULL),
    ('RS-2412', 1, 'Audit du réseau', 20, 100, 'Rapport d''audit remis.', 21),
    ('RS-2412', 2, 'Choix de l''outil', 45, 40, 'Deux outils comparés sur trois.', NULL),
    ('RS-2412', 3, 'Mise en service', 95, 0, NULL, NULL),
    ('RS-2412', 4, 'Rapport final', 118, 0, NULL, NULL),
    ('GL-2415', 1, 'Cahier des charges', 14, 0, NULL, NULL),
    ('GL-2415', 2, 'Réalisation', 90, 0, NULL, NULL),
    ('GL-2415', 3, 'Rapport final', 115, 0, NULL, NULL),
    ('GL-2318', 1, 'Cahier des charges', 14, 100, NULL, 15),
    ('GL-2318', 2, 'Réalisation', 90, 100, NULL, 92),
    ('GL-2318', 3, 'Rapport final', 115, 100, NULL, 117)
) AS v (student_number, position, title, due, percent, comment, validated)
JOIN students s ON s.student_number = v.student_number
JOIN internships i ON i.student_id = s.id;

INSERT INTO meetings (internship_id, scheduled_at, location, agenda, summary, status)
SELECT i.id, current_date + v.day + v.hour::time, v.location, v.agenda, v.summary, v.status
FROM (VALUES
    ('GL-2401', -50, '10:00', 'Salle B12', 'Réunion de démarrage', 'Objectifs et calendrier confirmés avec l''entreprise.', 'HELD'),
    ('GL-2401', -20, '14:30', 'Visioconférence', 'Revue de la conception', 'Conception acceptée. Prévoir les cas d''annulation.', 'HELD'),
    ('GL-2401', 6, '10:00', 'Salle B12', 'Point sur le développement', NULL, 'PLANNED'),
    ('GL-2407', -30, '09:00', 'Visioconférence', 'Avancement de la conception', 'Ajouter le mode hors connexion.', 'HELD'),
    ('GL-2407', 3, '15:00', 'Visioconférence', 'Validation de la conception', NULL, 'PLANNED'),
    ('SD-2403', 9, '11:00', 'Salle C04', 'Choix du modèle final', NULL, 'PLANNED'),
    ('RS-2412', 12, '09:30', 'Visioconférence', 'Démonstration de l''outil', NULL, 'PLANNED')
) AS v (student_number, day, hour, location, agenda, summary, status)
JOIN students s ON s.student_number = v.student_number
JOIN internships i ON i.student_id = s.id;

INSERT INTO observations (internship_id, author_id, type, content, created_at)
SELECT i.id, i.supervisor_id, v.type, v.content, current_date - v.days_ago + time '16:20'
FROM (VALUES
    ('GL-2401', 'OBSERVATION', 'Bonne compréhension du besoin. Le cahier des charges est clair et complet.', 41),
    ('GL-2401', 'RECOMMENDATION', 'Décrire dans le rapport les solutions écartées et les raisons du choix.', 20),
    ('GL-2401', 'RECOMMENDATION', 'Écrire les tests en même temps que le développement, sans attendre la phase de recette.', 5),
    ('GL-2407', 'OBSERVATION', 'La conception couvre bien le mode hors connexion.', 4),
    ('SD-2403', 'RECOMMENDATION', 'Comparer le modèle à une prévision simple avant de le complexifier.', 12),
    ('RS-2412', 'OBSERVATION', 'Audit complet, à présenter à l''entreprise.', 13)
) AS v (student_number, type, content, days_ago)
JOIN students s ON s.student_number = v.student_number
JOIN internships i ON i.student_id = s.id;

INSERT INTO deliverables (internship_id, title, description, url, submitted_at)
SELECT i.id, v.title, v.description, v.url, current_date - v.days_ago + time '18:05'
FROM (VALUES
    ('GL-2401', 'Cahier des charges', 'Version validée par l''entreprise.', 'https://exemple.test/cahier-des-charges', 42),
    ('GL-2401', 'Dossier de conception', 'Diagrammes UML et maquettes.', 'https://exemple.test/conception', 21),
    ('GL-2401', 'Prototype', 'Présenté sur place, sans lien public.', NULL, 8),
    ('GL-2407', 'Dossier de conception', NULL, 'https://exemple.test/livraisons', 5),
    ('SD-2403', 'Description des données', NULL, 'https://exemple.test/donnees', 20)
) AS v (student_number, title, description, url, days_ago)
JOIN students s ON s.student_number = v.student_number
JOIN internships i ON i.student_id = s.id;
