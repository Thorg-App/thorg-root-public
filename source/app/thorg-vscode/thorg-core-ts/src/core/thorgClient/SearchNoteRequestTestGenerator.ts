import { DateFilterRequest, SinceTimeFilter, SearchNotesRequest } from '@thorg/core-shared';

export class SearchNoteRequestTestGenerator {
  public static generateTestRequests(): SearchNotesRequest[] {
    const requests: SearchNotesRequest[] = [];

    // Search strings with date filter permutation.
    getTestSearchStrings().forEach((searchString) => {
      updateDateFilters().forEach((dateFilter) => {
        requests.push({
          searchString: searchString,
          updateDateFilter: dateFilter,
          noteNameTruncationMaxLength: 50,
        });
      });
    });

    getMaxResultCounts().forEach((maxResultCount) => {
      requests.push({
        searchString: 'searchString',
        noteNameTruncationMaxLength: 50,
      });
    });

    noteNameTruncationMaxLength().forEach((truncationMaxLength) => {
      requests.push({
        searchString: 'searchString',
        noteNameTruncationMaxLength: truncationMaxLength,
      });
    });

    inSubtreeNameFilters().forEach((inSubtreeNameFilter) => {
      requests.push({
        searchString: 'searchString',
        noteNameTruncationMaxLength: 50,
        inSubtreeNameFilter: inSubtreeNameFilter,
      });
    });

    return requests;
  }
}

function inSubtreeNameFilters(): (string | undefined)[] {
  return [
    undefined, // no hierarchy filter
    'root', // root hierarchy
    'subhierarchy', // subhierarchy
    'subhierarchy.subsubhierarchy', // nested hierarchy
    'anotherRoot/subhierarchy', // another nested hierarchy with /
  ];
}

function noteNameTruncationMaxLength(): number[] {
  return [
    5, // short truncation
    50, // medium truncation
    1000, // very long truncation
  ];
}

function updateDateFilters(): (DateFilterRequest | undefined)[] {
  function predefinedDateFilters(): DateFilterRequest[] {
    return Object.values(SinceTimeFilter).map((value) => {
      return {
        predefined: value,
      };
    });
  }

  function customDateFilters(): DateFilterRequest[] {
    return [
      {
        customRange: {
          fromInclusive: new Date(Date.now() - 24 * 60 * 60 * 1000).toISOString(), // 24 hours ago
          // no toInclusive means "up to now"
        },
      },
      {
        customRange: {
          // no fromInclusive means "from the beginning of time"
          toInclusive: new Date(Date.now() - 24 * 60 * 60 * 1000).toISOString(),
        },
      },
      {
        customRange: {
          fromInclusive: new Date(Date.now() - 24 * 60 * 60 * 1000).toISOString(), // 24 hours ago
          toInclusive: new Date(Date.now() - 12 * 60 * 60 * 1000).toISOString(),
        },
      },
    ];
  }

  return [undefined, ...predefinedDateFilters(), ...customDateFilters()];
}

function getMaxResultCounts(): (number | undefined)[] {
  return [
    undefined,
    1, // single result
    10, // small number of results
    1000, // very large number of results
  ];
}

function getTestSearchStrings() {
  const emtpyStrings = [
    // Empty strings
    '', // empty string
    ' ', // single space string
    '  ', // double space string
  ];

  const nonEmptyStrings = [
    'a', // single letter
    'ab', // double letter
    'word', // single word
    'wordWith!@#$%^&*()', // with special characters
    'word1 word2', // two words separated by space
    'word1  word2', // two words separated by 2 space
    // Unmatched query
    'somewordthatisnotgoingtobematchedatallverylongwithoutspaces', // unmatched, by itself
  ]
    .map((word) => {
      return [
        word,
        ` ${word}`, // leading space
        `${word} `, // trailing space
        ` ${word} `, // leading and trailing space
        `  ${word}   `, // multiple leading and trailing spaces
      ];
    })
    .flat();

  return [...emtpyStrings, ...nonEmptyStrings];
}
