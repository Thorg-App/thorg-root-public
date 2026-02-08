import React from 'react';
import { Note } from '@thorg/core-shared';

export interface HelloWorldProps {
  /**
   * The name to display in the greeting.
   * @default World
   */
  name?: string;
}

/**
 * HelloWorld is a simple component that displays a greeting message.
 * It can be used to demonstrate basic Storybook integration.
 *
 * The component imports the Note type from thorg-core-shared-ts.
 * Note has properties: vault, name, md, description, title
 */
export const HelloWorld: React.FC<HelloWorldProps> = ({
  name = 'World (with thorg-core-shared-ts Note type)',
}) => {
  // Create a dummy note to demonstrate the import works
  const dummyNote: Note = {
    id: 'hello-world-id',
    vault: 'demo',
    anchorPoint: 'anchor-point-value',
    name: 'hello-world',
    md: '# Hello World',
    description: 'A demo note',
    title: 'Hello World',
  };

  // Log the note type to demonstrate it's being used
  console.log('Note type imported from thorg-core-shared-ts:', dummyNote);

  return <h1 style={{ fontFamily: 'Arial, sans-serif', color: '#333' }}>Hello, {name}!</h1>;
};
