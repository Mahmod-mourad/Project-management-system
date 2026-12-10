-- The API used to accept any id in project_id, assignee_id and manager_id, so a
-- database that ran before that was fixed may hold links from one tenant into
-- another. The reads join straight through them. This clears those links and
-- touches nothing else, so it is safe to run again.

UPDATE tasks t SET project_id = NULL
  FROM projects p
 WHERE t.project_id = p.id AND t.tenant_id <> p.tenant_id;

UPDATE tasks t SET assignee_id = NULL
  FROM profiles u
 WHERE t.assignee_id = u.id AND t.tenant_id <> u.tenant_id;

UPDATE projects p SET manager_id = NULL
  FROM profiles u
 WHERE p.manager_id = u.id AND p.tenant_id <> u.tenant_id;

DELETE FROM project_members m
 USING projects p, profiles u
 WHERE m.project_id = p.id AND m.user_id = u.id AND p.tenant_id <> u.tenant_id;
