// Users: list and delete passenger accounts (endpoints of the account module).
if (Admin.requireLogin()) loadUsers();

async function loadUsers() {
  const body = document.getElementById("users");
  try {
    const users = await Admin.list("/user/viewall");
    body.innerHTML = users.length ? users.map((u) => `<tr>
        <td>${u.userLoginId}</td>
        <td>${Admin.esc(u.userName)}</td>
        <td>${Admin.esc(`${u.firstName || ""} ${u.lastName || ""}`)}</td>
        <td>${Admin.esc(u.email)}</td>
        <td>${Admin.esc(u.contact)}</td>
        <td class="actions"><button class="btn btn-sm btn-outline-danger" onclick="deleteUser(${u.userLoginId})">
          <i class="bi bi-trash"></i></button></td></tr>`).join("")
      : Admin.emptyRow(6, "No users have signed up yet.");
  } catch (e) {
    body.innerHTML = Admin.emptyRow(6, Admin.esc(e.message));
  }
}

async function deleteUser(id) {
  if (!confirm(`Delete user #${id}?`)) return;
  try {
    await Admin.api(`/user/delete/${id}`, { method: "DELETE" });
    Admin.toast("User deleted");
    loadUsers();
  } catch (e) { Admin.error(e); }
}
