import {ReplaceMe} from "../src/ReplaceMe";

describe("ReplaceMe example test", () => {
    const replaceMe = new ReplaceMe();
    it("should return expected message", () => {
        const expectedMessage = "REPLACE ME WITH A REAL CLASS";
        const actualMessage = replaceMe.getReplaceMeMessage();
        expect(actualMessage).toEqual(expectedMessage);
    })
})