pm.collectionVariables.unset("createdTask");

pm.test("POST creates a task and returns JSON", function () {
    pm.response.to.have.status(201);
    pm.response.to.be.json;
});

pm.test("The new task has a positive integer ID and the trimmed title", function () {
    const task = pm.response.json();
    const submitted = JSON.parse(pm.request.body.raw);
    pm.expect(task).to.be.an("object");
    pm.expect(Number.isSafeInteger(task.id)).to.be.true;
    pm.expect(task.id).to.be.above(0);
    pm.expect(task.title).to.equal(submitted.title.trim());
    pm.collectionVariables.set("createdTask", JSON.stringify(task));
});
