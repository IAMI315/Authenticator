import { describe, expect, it } from "vitest";

import { formatOtpCode } from "./theme";
import { nextSort, selectAllRows, toggleRowSelection, virtualRowRange } from "./uiModel";
import { computeRemaining } from "./useOtpClock";

describe("desktop list interaction state", () => {
  it("keeps creation time newest-first on first selection and toggles thereafter", () => {
    expect(nextSort({ field: "service", direction: "ascending" }, "created")).toEqual({
      field: "created",
      direction: "descending",
    });
    expect(nextSort({ field: "created", direction: "descending" }, "created")).toEqual({
      field: "created",
      direction: "ascending",
    });
  });

  it("adds direct checkbox selections without losing prior rows", () => {
    expect(toggleRowSelection(["one"], "two", true)).toEqual(["one", "two"]);
    expect(toggleRowSelection(["one", "two"], "one", true)).toEqual(["two"]);
    expect(toggleRowSelection(["one", "two"], "three", false)).toEqual(["three"]);
    expect(selectAllRows(["one"], ["one", "two"])).toEqual(["one", "two"]);
    expect(selectAllRows(["one", "two"], ["one", "two"])).toEqual([]);
  });

  it("keeps a large table's DOM window close to the viewport", () => {
    expect(virtualRowRange(800, 0, 348, 64)).toEqual({ start: 0, end: 22 });
    expect(virtualRowRange(800, 64 * 400, 348, 64)).toEqual({ start: 392, end: 414 });
    expect(virtualRowRange(800, 64 * 790, 348, 64)).toEqual({ start: 782, end: 800 });
  });

  it("formats grouped OTP digits and computes smooth local countdowns", () => {
    expect(formatOtpCode("482916")).toBe("482 916");
    expect(formatOtpCode("12345678")).toBe("1234 5678");
    expect(formatOtpCode("K7R4M")).toBe("K7R4M");
    expect(formatOtpCode("密钥无效", true)).toBe("密钥无效");
    expect(computeRemaining(30, false, 15_000)).toEqual({ seconds: null, progress: 0 });
    expect(computeRemaining(30, true, 15_000)).toEqual({ seconds: 15, progress: 0.5 });
  });
});
