import React from 'react';

export interface MyComponentProps {
  message: string;
}

export const MyComponent: React.FC<MyComponentProps> = ({ message }) => {
  return (
    <div>
      <h1>Hello from Thorg Presentation!</h1>
      <p>{message}</p>
    </div>
  );
};

// Add console log to ensure file is processed during build
console.log('MyComponent loaded');
