pm.test("GET returns a JSON array of tasks", function () {
    pm.response.to.have.status(200);
    pm.response.to.be.json;
    const tasks = pm.response.json();
    pm.expect(tasks).to.be.an("array");
    tasks.forEach(function (task) {
        pm.expect(Number.isSafeInteger(task.id)).to.be.true;
        pm.expect(task.id).to.be.above(0);
        pm.expect(task.title).to.be.a("string");
        pm.expect(task.title.trim()).not.to.be.empty;
    });
});

pm.test("The task created in step 1 occurs exactly once by ID", function () {
    const saved = pm.collectionVariables.get("createdTask");
    pm.expect(saved, "Run Create task first").to.be.a("string");
    const created = JSON.parse(saved);
    const matches = pm.response.json().filter(task => task.id === created.id);
    pm.expect(matches).to.deep.equal([created]);
});
