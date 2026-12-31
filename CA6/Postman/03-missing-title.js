pm.test("POST without a title returns Bad Request", function () {
    pm.response.to.have.status(400);
});

pm.test("The response explains the validation error and contains no task", function () {
    pm.response.to.be.json;
    pm.expect(pm.response.json()).to.deep.equal({ error: "Title is required" });
});
